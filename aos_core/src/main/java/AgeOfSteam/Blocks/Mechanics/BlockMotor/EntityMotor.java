package AgeOfSteam.Blocks.Mechanics.BlockMotor;

import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.*;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import ARLib.utils.BlockEntityBattery;
import ARLib.utils.VertexBufferCleaner;
import AgeOfSteam.ClientUtils;
import AgeOfSteam.Config.Config;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import static AgeOfSteam.Registry.ENTITY_MOTOR;
import static AgeOfSteam.Registry.SOUND_MOTOR;
import static AgeOfSteam.Static.*;

/**
 * Electric motor that doubles as a generator.
 * <ul>
 *   <li>Redstone signal: MOTOR, turns RF into torque.</li>
 *   <li>No signal: GENERATOR, brakes the shaft and turns that work into RF.</li>
 * </ul>
 *
 * Units: torque * angular velocity (rad/s) counts as RF/tick, scaled by
 * motor_rf_multiplier.
 *
 * Model (a game model, not a strict DC motor):
 * <pre>
 *   motor torque    = Fmax - K * speed,   Fmax = sqrt(4 * RFt * K)
 *   peak output     = Fmax^2 / (4K) = RFt          (100 % at half no-load speed)
 *   generator brake = K * speed
 *   heating         = (torque / K)^2 * R           (copper loss)
 *   cooling         = sigma * A * (T^4 - Tambient^4)
 * </pre>
 * Heating is a separate penalty. It is NOT subtracted from the RF or torque,
 * so energy is not strictly conserved once heat is counted.
 */
public class EntityMotor extends BlockEntity implements IMechanicalBlockProvider, INetworkTagReceiver, IEnergyStorage {

    // ------------------------------------------------------------------ tuning

    /** Size factor that the other constants scale with. */
    double n = 0.5;

    public double MOTOR_BASE_FRICTION = 5 * Math.sqrt(n);
    /** Slope of the torque/speed line. */
    public double K = 10 * n;
    public double myInertia = 10 * n;

    /** Higher value = temperature changes more slowly. */
    public double THERMAL_INERTIA = 100;
    public double AREA_FOR_HEAT_RADIATION = 1;
    /** Only affects heating. Matches a DC motor's copper loss while it equals K. */
    public double WIRE_RESISTANCE_FOR_HEAT_GENERATION = 10 * n;

    static final double KELVIN_OFFSET = 273.15;
    static final double AMBIENT_HEAT = 300;
    static final double MAX_HEAT = 500;
    double MAX_RPM = 200 / Math.sqrt(n);

    /** Torque that can be held forever at 95 % of MAX_HEAT (heating == cooling). */
    final double maxContinuousTorque = Math.sqrt(
            (Math.pow(MAX_HEAT * 0.95, 4) - Math.pow(AMBIENT_HEAT, 4)) * SB_CONSTANT * AREA_FOR_HEAT_RADIATION
                    / WIRE_RESISTANCE_FOR_HEAT_GENERATION) * K;

    // ------------------------------------------------------------------ saved state

    int rfPerTick = 100;
    int directionMultiplier = 1;
    double currentHeat = AMBIENT_HEAT;
    final BlockEntityBattery energyStorage;

    // ------------------------------------------------------------------ per-tick results (server)

    /** Read by the mechanical network. */
    double currentForceProduced;
    double currentResistance;

    /** Torque shown in the GUI, negative while generating. */
    private double displayTorque;
    /** Torque that heats the windings (without the RF multiplier). */
    private double heatingTorque;
    /** 0..1 */
    private double currentEfficiency;
    private int generatedRfPerTick;
    /** Fraction of an RF carried to the next tick, so slow generation is not lost. */
    private double rfRemainder;

    // ------------------------------------------------------------------ visuals

    private int sentHeatLevel;
    private int sentRpmLevel;
    private int clientHeatLevel;
    private int clientRpmLevel;

    public VertexBuffer vertexBuffer;
    public MeshData mesh;
    public int lastLight = -1;

    // ------------------------------------------------------------------ GUI

    GuiHandlerBlockEntity guiHandler;
    private guiModuleRotationalProgress rpmGauge;
    private guiModuleRotationalProgress torqueGauge;
    private guiModuleRotationalProgress efficiencyGauge;
    private guiModuleVerticalProgressBar heatBar;
    private guiModuleText torqueText;
    private guiModuleText rpmText;
    private guiModuleText efficiencyText;
    private guiModuleText powerText;
    private guiModuleText generationText;
    private guiModuleButton increasePower;
    private guiModuleButton decreasePower;
    private guiModuleButton invertRotation;

    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
        @Override
        public double getMaxStress() {
            return Double.MAX_VALUE;
        }

        @Override
        public double getInertia(Direction face) {
            return myInertia;
        }

        @Override
        public double getTorqueResistance(Direction face) {
            return currentResistance;
        }

        @Override
        public double getTorqueProduced(Direction face) {
            return currentForceProduced;
        }

        @Override
        public double getRotationMultiplierToInside(@org.jetbrains.annotations.Nullable Direction receivingFace) {
            return 1;
        }
    };

    public EntityMotor(BlockPos pos, BlockState blockState) {
        super(ENTITY_MOTOR.get(), pos, blockState);
        energyStorage = new BlockEntityBattery(this, 10000);
        buildGui();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            RenderSystem.recordRenderCall(() -> {
                vertexBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                VertexBufferCleaner.register(this, vertexBuffer);
            });
        }
    }

    private void buildGui() {
        guiHandler = new GuiHandlerBlockEntity(this);
        ResourceLocation button = ResourceLocation.fromNamespaceAndPath("arlib", "textures/gui/gui_button_black.png");

        heatBar = new guiModuleVerticalProgressBar(3, guiHandler, 10, 10);
        heatBar.bar = ResourceLocation.fromNamespaceAndPath("arlib", "textures/gui/gui_vertical_progress_bar_i.png");

        rpmGauge = new guiModuleRotationalProgress(1, guiHandler, 30, 10);
        rpmGauge.bg = ResourceLocation.fromNamespaceAndPath("arlib", "textures/gui/simple_scale_round_red_end.png");
        rpmText = new guiModuleText(5, "RPM", guiHandler, 35, 50, 0xFF000000, false);

        torqueGauge = new guiModuleRotationalProgress(2, guiHandler, 90, 10);
        torqueGauge.bg = ResourceLocation.fromNamespaceAndPath("arlib", "textures/gui/simple_scale_round_red_line_at_61.png");
        torqueText = new guiModuleText(4, "TORQUE", guiHandler, 100, 50, 0xFF000000, false);

        efficiencyGauge = new guiModuleRotationalProgress(9, guiHandler, 150, 10);
        efficiencyText = new guiModuleText(10, "", guiHandler, 155, 50, 0xFF000000, false);

        // bottom row: [-] power [+] generation [direction]
        decreasePower = new guiModuleButton(8, "-10", guiHandler, 5, 70, 24, 14, button, 64, 20);
        powerText = new guiModuleText(6, rfPerTick + " RF/t", guiHandler, 33, 74, 0xFF000000, false);
        increasePower = new guiModuleButton(7, "+10", guiHandler, 88, 70, 24, 14, button, 64, 20);
        generationText = new guiModuleText(12, "Gen: 0 RF/t", guiHandler, 116, 74, 0xFF000000, false);
        invertRotation = new guiModuleButton(11, "+", guiHandler, 188, 70, 18, 14, button, 64, 20);

        decreasePower.color = 0xFFFFFFFF;
        increasePower.color = 0xFFFFFFFF;
        invertRotation.color = 0xFFFFFFFF;

        guiHandler.getModules().add(heatBar);
        guiHandler.getModules().add(rpmGauge);
        guiHandler.getModules().add(rpmText);
        guiHandler.getModules().add(torqueGauge);
        guiHandler.getModules().add(torqueText);
        guiHandler.getModules().add(efficiencyGauge);
        guiHandler.getModules().add(efficiencyText);
        guiHandler.getModules().add(decreasePower);
        guiHandler.getModules().add(powerText);
        guiHandler.getModules().add(increasePower);
        guiHandler.getModules().add(generationText);
        guiHandler.getModules().add(invertRotation);
    }

    public void openGui() {
        if (level.isClientSide)
            guiHandler.openGui(215, 90, true);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        myMechanicalBlock.mechanicalOnload();
    }

    // ------------------------------------------------------------------ ticking

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntityMotor) t).tick();
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();
        if (level.isClientSide) {
            tickClient();
        } else {
            tickServer();
        }
    }

    private void tickServer() {
        guiHandler.serverTick();

        displayTorque = 0;
        heatingTorque = 0;
        currentEfficiency = 0;
        generatedRfPerTick = 0;
        currentForceProduced = 0;
        currentResistance = MOTOR_BASE_FRICTION;

        if (level.hasNeighborSignal(getBlockPos())) {
            runMotor();
        } else {
            runGenerator();
            pushEnergyToNeighbors();
        }

        updateTemperature();
        if (explodeIfOverLimit()) return;

        if(!guiHandler.playersTrackingGui.isEmpty())
            updateGui();

        syncVisualsIfChanged();
    }

    private void runMotor() {
        int consumed = Math.min(getEnergyStored(), rfPerTick);
        if (consumed <= 0) return; // no power: spin freely

        double facing = getBlockState().getValue(BlockMotor.FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1;
        double pushDirection = facing * directionMultiplier;
        // positive: shaft already turns the way we push
        double speed = myMechanicalBlock.internalVelocity * pushDirection;
        double multiplier = Config.INSTANCE.motor_rf_multiplier;

        double baseTorque = Math.max(0, Fmax_from_p_and_k(consumed, K) - K * speed);
        double torque = baseTorque * multiplier;

        currentForceProduced = torque * pushDirection;
        energyStorage.setEnergy(getEnergyStored() - consumed);

        displayTorque = torque;
        heatingTorque = baseTorque;

        // useful shaft power (after friction) / electrical power
        double input = consumed * multiplier;
        if (input > 0) {
            currentEfficiency = Math.max(0, torque - MOTOR_BASE_FRICTION) * Math.max(0, speed) / input;
        }
    }

    private void runGenerator() {
        double speed = Math.abs(myMechanicalBlock.internalVelocity);
        double fullBrake = K * speed;
        double availableRf = fullBrake * speed / Config.INSTANCE.motor_rf_multiplier;
        if (!(availableRf > 0) || Double.isInfinite(availableRf)) return;

        int freeCapacity = getMaxEnergyStored() - getEnergyStored();
        double exactRf = Math.min(availableRf + rfRemainder, freeCapacity);
        generatedRfPerTick = (int) exactRf;
        rfRemainder = exactRf - generatedRfPerTick;
        energyStorage.setEnergy(getEnergyStored() + generatedRfPerTick);

        // only brake as much as the buffer can take
        double brake = fullBrake * Math.min(1, freeCapacity / availableRf);
        if (brake <= 0) return;

        currentResistance += brake;
        displayTorque = -brake;
        heatingTorque = brake / Config.INSTANCE.motor_rf_multiplier; // same scaling as the motor
        // electrical power / shaft power taken (brake + friction)
        currentEfficiency = brake / (brake + MOTOR_BASE_FRICTION);
    }

    private void pushEnergyToNeighbors() {
        for (Direction direction : Direction.allShuffled(level.random)) {
            if (getEnergyStored() <= 0) return;
            IEnergyStorage neighbor = level.getCapability(Capabilities.EnergyStorage.BLOCK, getBlockPos().relative(direction), null);
            if (neighbor != null) {
                extractEnergy(neighbor.receiveEnergy(getEnergyStored(), false), false);
            }
        }
    }

    // ------------------------------------------------------------------ heat and limits

    private void updateTemperature() {
        double heating = Math.pow(heatingTorque / K, 2) * WIRE_RESISTANCE_FOR_HEAT_GENERATION;
        double cooling = (Math.pow(currentHeat, 4) - Math.pow(AMBIENT_HEAT, 4)) * SB_CONSTANT * AREA_FOR_HEAT_RADIATION;
        cooling = Math.clamp(cooling, -1000000, 1000000);
        currentHeat += (heating - cooling) / TPS / THERMAL_INERTIA;
    }

    /** 0 = 0 °C, 1 = explosion */
    private double heatFraction() {
        return (currentHeat - KELVIN_OFFSET) / (MAX_HEAT - KELVIN_OFFSET);
    }

    private double currentRpm() {
        return Math.abs(rad_to_degree(myMechanicalBlock.internalVelocity)) / 360 * 60;
    }

    private int heatLevel() {
        return (int) Math.round(heatFraction() * 10);
    }

    private int rpmLevel() {
        return (int) Math.round(currentRpm() / MAX_RPM * 10);
    }

    private boolean explodeIfOverLimit() {
        if (heatFraction() <= 1 && currentRpm() <= MAX_RPM) return false;

        BlockPos pos = getBlockPos();
        level.destroyBlock(pos, false);
        level.explode(null, pos.getX(), pos.getY(), pos.getZ(), 2, true, Level.ExplosionInteraction.BLOCK);
        level.setBlock(pos, Blocks.FIRE.defaultBlockState(), 3);
        return true;
    }

    // ------------------------------------------------------------------ GUI updates

    private void updateGui() {
        heatBar.setProgressAndSync(heatFraction());
        heatBar.setHoverInfoAndSync(Math.round(currentHeat - KELVIN_OFFSET) + "°C");

        double rpm = currentRpm();
        rpmGauge.setProgressAndSync(rpm / MAX_RPM);
        rpmText.setTextAndSync("RPM: " + Math.round(rpm));

        torqueText.setTextAndSync("T: " + Math.round(displayTorque));
        torqueGauge.setProgressAndSync(Math.abs(heatingTorque) / maxContinuousTorque * 0.61);

        efficiencyGauge.setProgressAndSync(currentEfficiency);
        efficiencyText.setTextAndSync("eff: " + Math.round(currentEfficiency * 100) + "%");

        generationText.setTextAndSync("Gen: " + generatedRfPerTick + " RF/t");
    }

    private void refreshControls() {
        powerText.setTextAndSync(rfPerTick + " RF/t");
        decreasePower.setTextAndSync(rfPerTick >= 20 ? "-10" : "-1");
        increasePower.setTextAndSync(rfPerTick >= 10 ? "+10" : "+1");
        invertRotation.setTextAndSync(directionMultiplier > 0 ? "+" : "-");
    }

    // ------------------------------------------------------------------ client visuals

    private void tickClient() {
        BlockPos pos = getBlockPos();

        for (int i = 0; i < clientHeatLevel - 7; i++) {
            double x = level.random.nextDouble() - 0.5;
            double y = level.random.nextDouble() - 0.5;
            double z = level.random.nextDouble() - 0.5;
            level.addParticle(new DustParticleOptions(new Vector3f(0.2f, 0.2f, 0.2f), 1f),
                    pos.getCenter().x + x, pos.getCenter().y + 0.5 + y, pos.getCenter().z + z, x, y, z);
        }

        double relativeSpeed = currentRpm() / MAX_RPM;
        if (relativeSpeed > 0.5 && level.getGameTime() % 5 == 0) {
            level.playSound(ClientUtils.getLocalPlayer(), pos, SOUND_MOTOR.get(), SoundSource.BLOCKS,
                    (float) Math.max(0, relativeSpeed-0.5) * 2, (float) (relativeSpeed - 0.5) * 4f);
        }
    }

    // ------------------------------------------------------------------ networking

    private CompoundTag writeVisuals(CompoundTag tag) {
        tag.putInt("heatLvl", heatLevel());
        tag.putInt("rpmLvl", rpmLevel());
        return tag;
    }

    private void readVisuals(CompoundTag tag) {
        if (tag.contains("heatLvl")) clientHeatLevel = tag.getInt("heatLvl");
        if (tag.contains("rpmLvl")) clientRpmLevel = tag.getInt("rpmLvl");
    }

    /** Sent only when a level changes, so traffic stays low. */
    private void syncVisualsIfChanged() {
        int heat = heatLevel();
        int rpm = rpmLevel();
        if (heat == sentHeatLevel && rpm == sentRpmLevel) return;

        sentHeatLevel = heat;
        sentRpmLevel = rpm;
        PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(getBlockPos()),
                PacketBlockEntity.getBlockEntityPacket(this, writeVisuals(new CompoundTag())));
    }

    /** Initial values travel with the chunk data, no request packet needed. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return writeVisuals(super.getUpdateTag(registries));
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        // no super call: it would run loadAdditional on this partial tag
        readVisuals(tag);
    }

    @Override
    public void readClient(CompoundTag tag) {
        myMechanicalBlock.mechanicalReadClient(tag);
        guiHandler.readClient(tag);
        readVisuals(tag);
    }

    @Override
    public void readServer(CompoundTag tag, ServerPlayer p) {
        myMechanicalBlock.mechanicalReadServer(tag, p);
        guiHandler.readServer(tag);

        if (!tag.contains("guiButtonClick")) return;
        int id = tag.getInt("guiButtonClick");
        if (id == 7) rfPerTick += rfPerTick >= 10 ? 10 : 1;
        if (id == 8) rfPerTick -= rfPerTick >= 20 ? 10 : 1;
        if (id == 11) directionMultiplier = -directionMultiplier;
        rfPerTick = Math.max(1, rfPerTick);
        refreshControls();
        setChanged();
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
        if (tag.contains("direction")) directionMultiplier = tag.getInt("direction");
        if (tag.contains("rfpt")) rfPerTick = tag.getInt("rfpt");
        if (tag.contains("heat")) currentHeat = tag.getDouble("heat");
        if (tag.contains("energy")) energyStorage.setEnergy(tag.getInt("energy"));
        refreshControls();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
        tag.putInt("direction", directionMultiplier);
        tag.putInt("rfpt", rfPerTick);
        tag.putDouble("heat", currentHeat);
        tag.putInt("energy", getEnergyStored());
    }

    // ------------------------------------------------------------------ helpers and interfaces

    /**
     * Stall torque for which the peak of (Fmax - k*v) * v equals the power p.
     *
     * @param p power
     * @param k torque/speed slope
     * @return Fmax
     */
    public static double Fmax_from_p_and_k(double p, double k) {
        return Math.sqrt(4 * p * k);
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction side) {
        if (side == getBlockState().getValue(BlockMotor.FACING)) {
            return myMechanicalBlock;
        }
        return null;
    }

    @Override
    public int receiveEnergy(int i, boolean b) {
        return energyStorage.receiveEnergy(i, b);
    }

    @Override
    public int extractEnergy(int i, boolean b) {
        return energyStorage.extractEnergy(i, b);
    }

    @Override
    public int getEnergyStored() {
        return energyStorage.getEnergyStored();
    }

    @Override
    public int getMaxEnergyStored() {
        return energyStorage.getMaxEnergyStored();
    }

    @Override
    public boolean canExtract() {
        return energyStorage.canExtract();
    }

    @Override
    public boolean canReceive() {
        return energyStorage.canReceive();
    }
}