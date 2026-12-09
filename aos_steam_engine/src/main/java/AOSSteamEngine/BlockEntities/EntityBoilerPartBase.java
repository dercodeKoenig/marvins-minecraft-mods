package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Blocks.IBoilerTankBlock;
import AOSSteamEngine.Blocks.IFireBoxBlock;
import AOSSteamEngine.Config;
import AOSSteamEngine.IBoilerPart;
import AOSSteamEngine.Registry;
import AOSSteamEngine.Utils;
import ARLib.utils.SimpleFluidContainer;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EntityBoilerPartBase extends BlockEntity implements IBoilerPart {

    // water should only move from input to main if not pressurized
    // else it requires mechanical energy to pump it in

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

    boolean isBurning = false; // is there still burning?
    double fuelEnergy; // remaining energy of fuel that is currently burning (like a piece of coal)
    double temperature = 200; // in kelvin please!
    double mbSteamCurrent = 0; // interpolate to a steam per tick target for stability reasons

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
                updateSteamTankCapacity();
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
        if (getMasterPos() == null) {
            temperature = 0;
            fuelEnergy = 0;
            isBurning = false;
        }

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
            if (fuelEnergy > 0) {
                // more boilers per firebox allows better heat transfer and faster burndown without overheating parts of the tank (otherwise radiation would punish higher tanks)
                double toBurnEnergy = fuelEnergy * Config.INSTANCE.Boiler_Burn_Fraction_Per_Tick * Math.pow(((double) tankBlocks / fireBoxes), 0.5);
                toBurnEnergy = Math.max(Config.INSTANCE.Solid_Fuel_joule_Per_Tick, toBurnEnergy);
                fuelEnergy -= toBurnEnergy;
                deltaT = toBurnEnergy / thermalMass;
                isBurning = true;
            } else {
                isBurning = false;
            }

            // radiate heat away
            double radiationEnergy = Math.clamp(
                    (Math.pow(temperature, 4) - Math.pow(ambientTemp, 4)) * Utils.SB_CONSTANT * surfaceArea
                    , -100000, 100000);
            deltaT -= radiationEnergy / thermalMass;

            if (Math.abs(deltaT) > 0.00001) {
                temperature += deltaT;
                temperature = Math.max(0, temperature);
                setChanged();
            }

            // convert water to steam
            double boilingTemp = getBoilingPointK();
            double overHeat = temperature - boilingTemp;
            double overEnergy = overHeat * thermalMass;
            double steamTargetMb = (1000 * overEnergy / Config.INSTANCE.Water_Latent_Heat);
            mbSteamCurrent += (steamTargetMb - mbSteamCurrent) * 0.01;
            mbSteamCurrent = Math.max(0, mbSteamCurrent);
            int canSteamMb = (int) mbSteamCurrent;
            if (canSteamMb > 0) {
                int canFillMax = steamTank.getCapacity() - steamTank.getFluidAmount();
                int canExtractMax = waterTank.getFluidAmount();
                int steamedMb = Math.min(canExtractMax, canSteamMb);
                int produced = (int) (steamedMb * Config.INSTANCE.Steam_Water_Ratio);
                int exhausted = Math.max(0, produced - canFillMax);
                int filled = Math.min(produced, canFillMax);
                waterTank.drain(steamedMb, IFluidHandler.FluidAction.EXECUTE);
                steamTank.fill(new FluidStack(Registry.STEAM.get(), filled), IFluidHandler.FluidAction.EXECUTE);
                exhaustSteam(exhausted);

                double energyUsed = (double) steamedMb / 1000 * Config.INSTANCE.Water_Latent_Heat;
                temperature -= energyUsed / getThermalMass();
            }

            // drain steam into output pipes from tank valves
            int maxDrain = (int) (getPressure() / Config.INSTANCE.Boiler_Max_Pressure * Config.INSTANCE.Boiler_Valve_Max_Output);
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
                            //System.out.println(canFill);
                        }
                    }
                }
            }
        }
    }

    public double getTemperature() {
        return temperature;
    }

    public void addFuelEnergy(double energy) {
        this.fuelEnergy += energy;
    }

    public double getRemainingFuelEnergy() {
        return fuelEnergy;
    }

    public void exhaustSteam(int amount) {
        steamTank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
    }

    public double getThermalMass() {
        double waterBuckets = (double) waterTank.getFluidAmount() / 1000;
        double waterInertia = waterBuckets * Config.INSTANCE.Water_Heat_Capacity;
        double tankInertia = Config.INSTANCE.Boiler_Thermal_Inertia_Per_m2_surface * surfaceArea;
        return waterInertia + tankInertia;
    }

    public double getBoilingPointK() {
        double pressureAtm = getPressure();
        // At 1 atm -> 373.15 K (100 °C). Scales gently with pressure.
        // Example: +15 K per additional atm above 1 atm (tweak to taste)
        return 373.15 + Math.max(0.0, pressureAtm - 1.0) * 15.0;
    }

    public double getPressure() {
        return Math.max(1, (double) steamTank.getFluidAmount() / steamTank.getCapacity() * Config.INSTANCE.Boiler_Max_Pressure);
    }

    public int getBaseSteamCapacity() {
        return waterTank.getCapacity() - waterTank.getFluidAmount() + 1000;
    }

    public void updateSteamTankCapacity() {
        int newCapacity = (int) (getBaseSteamCapacity() * Config.INSTANCE.Boiler_Max_Pressure);
        int existing = steamTank.getFluidAmount();
        if (existing > newCapacity) {
            exhaustSteam(existing - newCapacity);
        }
        steamTank.setCapacity(newCapacity);
        setChanged();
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
        // whatever.... ensure we know the blocks and numbers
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
        updateSteamTankCapacity();
        computeBoilerSurfaceArea(new HashSet<>(children));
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
    }
}