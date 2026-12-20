package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Config;
import AOSSteamEngine.Utils;
import ARLib.ARLibRegistry;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.guiModuleButton;
import ARLib.gui.modules.guiModuleFluidTankDisplay;
import ARLib.gui.modules.guiModuleRotationalProgress;
import ARLib.gui.modules.guiModuleRotationalProgressRotated90;
import ARLib.holoProjector.itemHoloProjector;
import ARLib.multiblockCore.BlockMultiblockMaster;
import ARLib.multiblockCore.EntityMultiblockMaster;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import ARLib.utils.DimensionUtils;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import AgeOfSteam.Registry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.*;

import static AOSSteamEngine.Registry.*;
import static ARLib.gui.modules.guiModuleButton.BuiltinButtons.BTN_H;
import static ARLib.gui.modules.guiModuleButton.BuiltinButtons.BTN_W;
import static AgeOfSteam.Registry.CASING_SLAB;

public class EntitySteamEngine extends EntityMultiblockMaster implements IMechanicalBlockProvider, INetworkTagReceiver {

    public static Object[][][] structure = {
            {
                    {'B', 'A', 'B'},
                    {'C', 'a', 'C'},
                    {'C', 'c', 'C'},
            }
    };
    public static HashMap<Character, List<Block>> charMapping = new HashMap<>();

    static {
        List<Block> c = new ArrayList<>();
        c.add(STEAM_ENGINE.get());
        charMapping.put('c', c);

        List<Block> C = new ArrayList<>();
        C.add(CASING_SLAB.get());
        charMapping.put('C', C);

        List<Block> B = new ArrayList<>();
        B.add(STEAM_ENGINE_HEAVY_BEARING.get());
        charMapping.put('B', B);

        List<Block> a = new ArrayList<>();
        a.add(Blocks.AIR);
        charMapping.put('a', a);

        List<Block> A = new ArrayList<>();
        A.add(STEAM_ENGINE_CRANKSHAFT.get());
        charMapping.put('A', A);

    }

    public FluidTank inputTank = new FluidTank(Config.INSTANCE.Steam_Engine_Pressure_Buffer, Utils::isSteam) {
        // usually you would have the entire pipes and boiler pressurized and not just the piston chamber
        // so the input tank will act as this "buffer" to calculate pressure so that no all pressure is lost on every piston move
        // the large capacity is used to represent the pipe and boiler pressure
        @Override
        public void onContentsChanged() {
            setChanged();
        }
    };
    public FluidTank frontTank = new FluidTank(4000, Utils::isSteam) {
        @Override
        public void onContentsChanged() {
            setChanged();
        }
    };
    public FluidTank backTank = new FluidTank(4000, Utils::isSteam) {
        @Override
        public void onContentsChanged() {
            setChanged();
        }
    };
    GuiHandlerBlockEntity guiHandler = new GuiHandlerBlockEntity(this);
    guiModuleRotationalProgress torqueBar;
    guiModuleButton valveButton;
    double currentForce = 0;
    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
        @Override
        public double getMaxStress() {
            return 10000;
        }

        @Override
        public double getInertia(Direction direction) {
            return 1;
        }

        @Override
        public double getTorqueResistance(Direction direction) {
            return 50;
        }

        @Override
        public double getTorqueProduced(Direction direction) {
            // the direction is dictated by the steering gear of the model at 115°.
            // the engine can not run the other direction!
            // has to be adjusted per facing
            // also using K here to prevent velocity to go too high
            double force = currentForce * getRotationDirection();
            double K = 50;
            force = Math.signum(force) * Math.max(Math.abs(force) - Math.abs(internalVelocity) * K, 0);
            return force;
        }

        @Override
        public double getRotationMultiplierToInside(@org.jetbrains.annotations.Nullable Direction direction) {
            return 1;
        }
    };

    int steamLevel; // 0 - 10
    int lastSentSteamLevel; // 0 - 10
    int steamLevelSteps = 50;
    double lastRotation;
    /** the valve button state: when closed the engine refuses steam and its input tank is fully drained */
    public boolean valveOpen = true;


    public EntitySteamEngine(BlockPos pos, BlockState blockState) {
        super(ENTITY_STEAM_ENGINE.get(), pos, blockState);
        super.forwardInteractionToMaster = true;
        guiHandler.modules.add(
                new guiModuleFluidTankDisplay(0, frontTank, 0, guiHandler, 10, 10)
        );
        guiHandler.modules.add(
                new guiModuleFluidTankDisplay(1, backTank, 0, guiHandler, 30, 10)
        );
        torqueBar = new guiModuleRotationalProgressRotated90(2, guiHandler, 60, 60);
        guiHandler.modules.add(torqueBar);
        valveButton = new guiModuleButton(3, "Valve", guiHandler, 18, 70, 64, 16, guiModuleButton.BuiltinButtons.BTN_BLACK, 0, 0);
        guiHandler.modules.add(valveButton);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        myMechanicalBlock.mechanicalOnload();
        if (!level.isClientSide) {
            if (!getBlockState().getValue(BlockMultiblockMaster.STATE_MULTIBLOCK_FORMED))
                placeStructurePreview();
        } else {
            CompoundTag info = new CompoundTag();
            info.put("client_onLoad", new CompoundTag());
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, info));
        }
    }

    public void placeStructurePreview() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        CompoundTag info = new CompoundTag();
        info.putString("dimension", DimensionUtils.getLevelId(level));
        info.putString("selectedMachine", "Steam Engine");
        info.putInt("y", 0);
        BlockPos offset = (new BlockPos(0, 0, 0)).relative(facing.getClockWise()).relative(facing, 2);
        info.putInt("posX", this.getBlockPos().getX() + offset.getX());
        info.putInt("posY", this.getBlockPos().getY());
        info.putInt("posZ", this.getBlockPos().getZ() + offset.getZ());
        info.putInt("stepX", facing.getStepX());
        info.putInt("stepZ", facing.getStepZ());
        ((itemHoloProjector) ARLibRegistry.ITEM_HOLOPROJECTOR.get()).placeLayer(info);
    }

    public int getRotationDirection() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return (facing == Direction.NORTH || facing == Direction.EAST) ? -1 : 1;
    }

    public double getRotationProgress() {
        return (getRotationDirection() * myMechanicalBlock.currentRotation + 540) % 360;
    }

    public IFluidHandler getFluidHandler(Direction face) {
        if (face == Direction.UP && getBlockState().getValue(BlockMultiblockMaster.STATE_MULTIBLOCK_FORMED) && valveOpen)
            return inputTank;
        return null;
    }

    public void setValveOpen(boolean open) {
        this.valveOpen = open;
        if (!open) {
            inputTank.setFluid(FluidStack.EMPTY);
        }
        setChanged();
    }

    public void equalizePressure(FluidTank target) {
        // equalize pressure (relative fill) between input tank (simulated pipes/boiler) and piston chamber
        int inCap = inputTank.getCapacity();
        int outCap = target.getCapacity();
        if (inCap <= 0 || outCap <= 0) return;

        int inAmt = inputTank.getFluidAmount();
        int outAmt = target.getFluidAmount();
        if (inAmt <= 0) return;

        // Positive when inputTank has a higher fill ratio than target
        double diff = ((double) inAmt / inCap) - ((double) outAmt / outCap);
        if (diff <= 0.0) return;

        // Exact mB needed from inputTank to equalize fill ratios
        long numerator = (long) outCap * inAmt - (long) inCap * outAmt;
        long denom = (long) inCap + outCap;
        int toMove = (int) Math.min(inAmt, Math.max(0L, numerator / denom));
        if (toMove == 0) return;

        // 1. Simulate drain from inputTank
        FluidStack simulatedDrain = inputTank.drain(toMove, IFluidHandler.FluidAction.SIMULATE);
        if (simulatedDrain.isEmpty()) return;

        // 2. Check how much target can actually accept
        int accepted = target.fill(simulatedDrain, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return;

        // 3. Commit drain and fill
        FluidStack drained = inputTank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
        target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
    }

    private void chuff() {
        level.playLocalSound(
                getBlockPos().getX() + 0.5,
                getBlockPos().getY() + 0.5,
                getBlockPos().getZ() + 0.5,
                SOUND_STEAM_ENGINE.get(),
                SoundSource.BLOCKS,
                (float) Math.pow((double) steamLevel / steamLevelSteps, 0.5) * 0.1f,
                0.95f + level.random.nextFloat() * 0.1f,
                false
        );
        Direction targetDir = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise();
        Vec3 target = getBlockPos().relative(targetDir).getCenter();
        for (int i = 0; i < (double) steamLevel / steamLevelSteps * 20; i++) {
            double speed = 0.02 + (Math.random() - 0.5) / 20;
            level.addParticle(ParticleTypes.WHITE_SMOKE,
                    target.x, target.y + 0.05, target.z,
                    (targetDir.getStepX() + (Math.random() - 0.5) / 2) * speed,
                    (Math.random() / 10) * speed,
                    (targetDir.getStepZ() + (Math.random() - 0.5) / 2) * speed);
        }
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();

        if (level.isClientSide) {
            double rotation = getRotationProgress();
            if (rotation > 155 && lastRotation < 155)
                chuff();
            if (rotation > 335 && lastRotation < 335)
                chuff();
            lastRotation = rotation;
        }

        if (!level.isClientSide) {
            guiHandler.serverTick();

            if (level.getGameTime() % 100 == 0 && !getBlockState().getValue(BlockMultiblockMaster.STATE_MULTIBLOCK_FORMED))
                scanStructure();

            double rotation = getRotationProgress();
            double rotationRad = rotation / 180 * Math.PI;

            frontTank.setCapacity((int) ((0.2 + (1 + Math.cos(rotationRad + Math.PI))) * Config.INSTANCE.Steam_Engine_Pressure_Chamber_Capacity));
            backTank.setCapacity((int) ((0.2 + (1 + Math.cos(rotationRad))) * Config.INSTANCE.Steam_Engine_Pressure_Chamber_Capacity));
            
            int toLose = (int) (Config.INSTANCE.Steam_Engine_Steam_Loss_Per_Tick_Per_Bucket * inputTank.getFluidAmount() / 1000);
            inputTank.drain(toLose, IFluidHandler.FluidAction.EXECUTE);

            if (rotation > 352.5 || rotation < 137.5) {
                // front steam inlet open
                equalizePressure(frontTank);
            }
            if (rotation > 155 && rotation < 335) {
                // front steam outlet open
                frontTank.drain(frontTank.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
            }

            if (rotation > 172.5 && rotation < 317.5) {
                // back steam inlet open
                equalizePressure(backTank);
            }
            if (rotation > 335 || rotation < 155) {
                // back steam outlet open
                backTank.drain(backTank.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
            }

            double pressureDiff = (double) frontTank.getFluidAmount() / frontTank.getCapacity() - (double) backTank.getFluidAmount() / backTank.getCapacity();
            currentForce = Math.sin(rotationRad) * Config.INSTANCE.Steam_Engine_Max_Torque * Math.clamp(pressureDiff, -1, 1);

            if (!guiHandler.playersTrackingGui.isEmpty()) {
                torqueBar.setProgressAndSync(currentForce / Config.INSTANCE.Steam_Engine_Max_Torque);
            }

            steamLevel = steamLevelSteps * inputTank.getFluidAmount() / inputTank.getCapacity();
            if (steamLevel != lastSentSteamLevel) {
                lastSentSteamLevel = steamLevel;
                PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
            }

            if(!guiHandler.playersTrackingGui.isEmpty()){
                valveButton.setBackgroundAndSync(valveOpen ? guiModuleButton.BuiltinButtons.BTN_GREEN : guiModuleButton.BuiltinButtons.BTN_RED, BTN_W, BTN_H);
            }
        }
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer)
            guiHandler.signalOpenGui(serverPlayer, 100, 90, true);
        return InteractionResult.SUCCESS;
    }

    public CompoundTag getUpdateTag() {
        CompoundTag info = new CompoundTag();
        info.putInt("steamLevel", steamLevel);
        return info;
    }

    public void readUpdateTag(CompoundTag tag) {
        if (tag.contains("steamLevel"))
            steamLevel = tag.getInt("steamLevel");
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer serverPlayer) {
        super.readServer(compoundTag, serverPlayer);
        myMechanicalBlock.mechanicalReadServer(compoundTag, serverPlayer);
        if (compoundTag.contains("guiButtonClick") && compoundTag.getInt("guiButtonClick") == 3) {
            setValveOpen(!valveOpen);
        }
        guiHandler.readServer(compoundTag);
        if (compoundTag.contains("client_onLoad"))
            PacketDistributor.sendToPlayer(serverPlayer, PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        super.readClient(compoundTag);
        myMechanicalBlock.mechanicalReadClient(compoundTag);
        guiHandler.readClient(compoundTag);
        readUpdateTag(compoundTag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("valveOpen", valveOpen);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        valveOpen = !tag.contains("valveOpen") || tag.getBoolean("valveOpen");
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
    }

    @Override
    public Object[][][] getStructure() {
        return structure;
    }

    @Override
    public HashMap<Character, List<Block>> getCharMapping() {
        return charMapping;
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction direction) {
        return null;
    }

    @Override
    public Map<Direction, AbstractMechanicalBlock> getConnectedParts(IMechanicalBlockProvider mechanicalBlockProvider, @Nullable AbstractMechanicalBlock MechanicalBlock) {
        Map<Direction, AbstractMechanicalBlock> parts = new HashMap<>();
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (level.getBlockEntity(getBlockPos().relative(facing, 2)) instanceof EntitySteamEngineCrankshaft cs) {
            if (cs.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == facing)
                parts.put(facing, cs.myMechanicalBlock);
        }
        return parts;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }
}
