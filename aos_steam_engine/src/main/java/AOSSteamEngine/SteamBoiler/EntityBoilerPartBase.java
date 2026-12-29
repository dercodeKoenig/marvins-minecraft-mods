package AOSSteamEngine.SteamBoiler;

import AOSSteamEngine.Config;
import AOSSteamEngine.Registry;
import AOSSteamEngine.Utils;
import ARLib.utils.SimpleFluidContainer;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EntityBoilerPartBase extends BlockEntity implements IBoilerPart {

    // water should only move from input to main if not pressurized
    // else it requires mechanical energy to pump it in ?

    public BlockPos masterPos;
    public List<BlockPos> children = new ArrayList<>();
    public List<Pair<BlockPos, Direction>> outputValves = new ArrayList<>();
    public int fireBoxes = 0;
    public int tankBlocks = 0;
    public double surfaceArea = 0;

    public ItemStackHandler waterBucketInventory;
    public FluidTank waterInputTank;
    public FluidTank waterTank;
    public FluidTank steamTank;
    public SimpleFluidContainer waterContainer;

    public boolean isBurning = false; // is there still burning?
    public double burnTicksRemaining = 0;
    public double temperature = 200; // in kelvin please!

    public EntityBoilerPartBase(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
        waterBucketInventory = new ItemStackHandler(2) {
            @Override
            public void onContentsChanged(int slot) {
                setChanged();
            }
        };
        waterInputTank = new FluidTank(1000, (stack) -> stack.getFluid().isSame(Fluids.WATER)) {
            @Override
            public void onContentsChanged() {
                setChanged();
            }
        };
        waterTank = new FluidTank(1000) {
            @Override
            public void onContentsChanged() {
                setChanged();
            }
        };
        steamTank = new FluidTank(1000) {
            @Override
            public void onContentsChanged() {
                setChanged();
            }
        };
        waterContainer = new SimpleFluidContainer(waterInputTank, waterBucketInventory);
    }

    public void tick() {
        if (isMaster() && !level.isClientSide) {
            waterContainer.performPossibleFluidTransfer();

            double ambientTemp = Utils.getBiomeTemp(level.getBiome(getBlockPos()).value());
            double thermalMass = getThermalMass();

            // drain water into main tank
            int maxFill = waterTank.getCapacity() - waterTank.getFluidAmount();
            FluidStack drained = waterInputTank.drain(maxFill, IFluidHandler.FluidAction.EXECUTE);
            if (!drained.isEmpty()) {
                double energyExisting = temperature * thermalMass;
                double thermalMassDrained = (double) drained.getAmount() / 1000 * Config.INSTANCE.Water_Heat_Capacity;
                double energyAdded = ambientTemp * thermalMassDrained;
                double energyNew = energyExisting + energyAdded;
                waterTank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                thermalMass = getThermalMass();
                temperature = energyNew / thermalMass;
            }

            double deltaT = 0;

            // burn added fuel energy slowly (not explosive all at once burn)
            if (burnTicksRemaining > 0) {
                // every firebox can burn 1 tick
                // more boilers per firebox allows better heat transfer and faster burndown without overheating parts of the tank (otherwise radiation would punish higher tanks)
                double toBurnTicks = Math.min(burnTicksRemaining, fireBoxes);
                burnTicksRemaining -= toBurnTicks;
                double energyAdded = getBurnEnergyPerTick() * toBurnTicks;
                deltaT = energyAdded / thermalMass;
                isBurning = true;
            } else {
                isBurning = false;
            }

            // radiate heat away
            double radiationEnergy = Math.clamp(
                    (Math.pow(temperature, 4) - Math.pow(ambientTemp, 4)) * Utils.SB_CONSTANT * surfaceArea
                    , -100000000, 100000000);
            deltaT -= radiationEnergy / thermalMass;

            if (Math.abs(deltaT) > 0.00001) {
                temperature += deltaT;
                temperature = Math.max(0, temperature);
                setChanged();
            }

            // convert water to steam
            double boilingTemp = 100 + 273.15;
            double steamMultiplier = Math.max(0, (temperature - boilingTemp) / Config.INSTANCE.Boiler_Target_Heat) * waterTank.getFluidAmount() / 1000;
            double steamTarget = steamMultiplier * Config.INSTANCE.Boiler_Target_Steam;
            if (steamTarget > 0) {
                double waterTarget = Math.min(steamTarget / Config.INSTANCE.Steam_Water_Ratio, waterTank.getFluidAmount());
                int waterTargetInt = (int) waterTarget;
                if (waterTargetInt == 0) waterTargetInt = Math.random() < waterTarget ? 1 : 0;
                int producedSteam = (int) (waterTargetInt * Config.INSTANCE.Steam_Water_Ratio);

                int canFillMax = steamTank.getCapacity() - steamTank.getFluidAmount();
                int filled = Math.min(producedSteam, canFillMax);

                waterTank.drain(waterTargetInt, IFluidHandler.FluidAction.EXECUTE);
                steamTank.fill(new FluidStack(Registry.STEAM.get(), filled), IFluidHandler.FluidAction.EXECUTE);

                double energyUsed = (double) waterTargetInt / 1000 * Config.INSTANCE.Water_Latent_Heat;
                temperature -= energyUsed / getThermalMass();
            }

            // drain steam into output pipes from tank valves
            int maxDrain = (int) ((double) steamTank.getFluidAmount() / steamTank.getCapacity() * Config.INSTANCE.pipeFlowRate * 1.1);
            int validValves = 0;
            if (maxDrain > 0) {
                for (Pair<BlockPos, Direction> valve : outputValves) {
                    BlockPos pos = valve.getFirst().relative(valve.getSecond());
                    Direction face = valve.getSecond().getOpposite();
                    if (level.getCapability(Capabilities.FluidHandler.BLOCK, pos, face) instanceof IFluidHandler handler) {
                        int canFill = handler.fill(steamTank.getFluid(), IFluidHandler.FluidAction.SIMULATE);
                        if (canFill > 0)
                            validValves++;
                    }
                }
            }
            if (validValves > 0) {
                int fillPerValve = maxDrain / validValves + 1;
                for (Pair<BlockPos, Direction> valve : outputValves) {
                    BlockPos pos = valve.getFirst().relative(valve.getSecond());
                    Direction face = valve.getSecond().getOpposite();
                    if (level.getCapability(Capabilities.FluidHandler.BLOCK, pos, face) instanceof IFluidHandler handler) {
                        int canFill = handler.fill(steamTank.drain(fillPerValve, IFluidHandler.FluidAction.SIMULATE), IFluidHandler.FluidAction.SIMULATE);
                        if (canFill > 0) {
                            handler.fill(steamTank.drain(canFill, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                        }
                    }
                }
            }
        }
    }

    public double getBurnEnergyPerTick() {
        return Config.INSTANCE.Solid_Fuel_joule_Per_Tick;
    }

    public double getTemperature() {
        return temperature;
    }

    public void addBurnTime(double ticks) {
        this.burnTicksRemaining += ticks;
    }

    public double getRemainingBurnTicks() {
        return burnTicksRemaining;
    }

    public double getThermalMass() {
        double waterBuckets = (double) waterTank.getFluidAmount() / 1000;
        double waterInertia = waterBuckets * Config.INSTANCE.Water_Heat_Capacity;
        double tankInertia = Config.INSTANCE.Boiler_Thermal_Inertia_Per_Tank_Block * tankBlocks;
        return waterInertia + tankInertia;
    }

    public void computeBoilerSurfaceArea(Set<BlockPos> tankBlocks) {
        surfaceArea = 0.0;
        for (BlockPos pos : tankBlocks) {
            for (Direction dir : Direction.values()) {
                if (!tankBlocks.contains(pos.relative(dir))) {
                    surfaceArea += 1.0;
                }
            }
        }
    }

    public void iterateChildren() {
        // ensure we know the blocks and numbers
        int tankCapacity = 0;
        fireBoxes = 0;
        tankBlocks = 0;
        outputValves.clear();
        for (BlockPos p : children) {
            ensureLoaded(level, p);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof IBoilerTankBlock tankBlock) {
                tankCapacity += tankBlock.getWaterCapacity(s, p, level);
                tankBlocks++;
                for (Direction i : tankBlock.getOutputValveDirections(s, p, level)) {
                    outputValves.add(Pair.of(p, i));
                }
            }
            if (s.getBlock() instanceof IFireBoxBlock fireBoxBlock) {
                fireBoxes++;
            }
        }
        waterTank.setCapacity(tankCapacity);
        steamTank.setCapacity(tankCapacity * 4);
        computeBoilerSurfaceArea(new HashSet<>(children));
    }

    public void spawnFireParticles() {
        if (Math.random() < 0.75)
            return;
        double sx = 0;
        double sz = 0;
        if (Math.random() < 0.5) sx = Math.random() < 0.5 ? -0.52 : 0.52;
        else sz = Math.random() < 0.5 ? -0.52 : 0.52;
        Vec3 pos = getBlockPos().getCenter().add(sx, 0, sz);
        ((ServerLevel) level).sendParticles(
                ParticleTypes.FLAME,
                pos.x + (sx == 0 ? (Math.random() - 0.5) * 0.4 : 0),
                pos.y + (Math.random() - 0.5) * 0.2,
                pos.z + (sz == 0 ? (Math.random() - 0.5) * 0.4 : 0),
                level.random.nextInt(3),
                (Math.random() - 0.5) * 0.1,
                (Math.random() - 0.5) * 0.1,
                (Math.random() - 0.5) * 0.1,
                0.002
        );
    }

    public void popInventory() {
        waterInputTank.setFluid(FluidStack.EMPTY);
        waterTank.setFluid(FluidStack.EMPTY);
        steamTank.setFluid(FluidStack.EMPTY);
        waterContainer.popItems(level, getBlockPos());
        setChanged();
    }

    @Override
    public void onLoad() {
        if(!level.isClientSide)
            iterateChildren();
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    @Override
    public @Nullable BlockPos getMasterPos() {
        return masterPos;
    }

    @Override
    public void setMasterPos(@Nullable BlockPos pos) {
        masterPos = pos;
        temperature = 0;
        burnTicksRemaining = 0;
        isBurning = false;
        popInventory();
        setChanged();
    }

    @Override
    public void onStructureComplete(List<BlockPos> children) {
        this.children = new ArrayList<>(new HashSet<>(children));
        iterateChildren();
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putDouble("waterTemperature", temperature);

        if (masterPos != null)
            tag.put("masterPos", NbtUtils.writeBlockPos(masterPos));

        ListTag childrenTag = new ListTag();
        for (BlockPos p : children) {
            CompoundTag t = new CompoundTag();
            t.put("pos", NbtUtils.writeBlockPos(p));
            childrenTag.add(t);
        }
        tag.put("children", childrenTag);

        tag.put("water", waterTank.writeToNBT(registries, new CompoundTag()));
        tag.put("waterInput", waterInputTank.writeToNBT(registries, new CompoundTag()));
        tag.put("steam", steamTank.writeToNBT(registries, new CompoundTag()));
        tag.put("waterBuckets", waterBucketInventory.serializeNBT(registries));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = tag.getDouble("waterTemperature");

        if (tag.contains("masterPos"))
            masterPos = NbtUtils.readBlockPos(tag, "masterPos").get();

        children.clear();
        ListTag childrenTag = tag.getList("children", Tag.TAG_COMPOUND);
        for (int i = 0; i < childrenTag.size(); i++) {
            children.add(NbtUtils.readBlockPos(childrenTag.getCompound(i), "pos").get());
        }

        waterTank.readFromNBT(registries, tag.getCompound("water"));
        waterInputTank.readFromNBT(registries, tag.getCompound("waterInput"));
        steamTank.readFromNBT(registries, tag.getCompound("steam"));
        waterBucketInventory.deserializeNBT(registries, tag.getCompound("waterBuckets"));
    }
}