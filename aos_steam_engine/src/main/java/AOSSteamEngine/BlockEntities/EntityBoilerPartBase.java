package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Blocks.IBoilerTankBlock;
import AOSSteamEngine.Blocks.IFireBoxBlock;
import AOSSteamEngine.IBoilerPart;
import ARLib.utils.SimpleFluidContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class EntityBoilerPartBase extends BlockEntity implements IBoilerPart {

    public BlockPos masterPos;
    public List<BlockPos> children = new ArrayList<>();
    public int fireBoxes = 0;

    public ItemStackHandler waterBucketInventory;
    public FluidTank waterTank;
    public FluidTank steamTank;
    public SimpleFluidContainer waterContainer;

    boolean isBurning = false; // is there still burning?
    double fuelEnergy; // remaining energy of fuel that is currently burning
    double systemEnergy; // heat energy in the watertank

    public EntityBoilerPartBase(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
        waterBucketInventory = new ItemStackHandler(2) {
            @Override
            public void onContentsChanged(int slot) {
                setChanged();
            }
        };
        waterTank = new FluidTank(1000, (stack) -> stack.getFluid().isSame(Fluids.WATER)) {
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
        waterContainer = new SimpleFluidContainer(waterTank, waterBucketInventory);
    }

    public void tick() {
        if (isMaster() && !level.isClientSide) {
            waterContainer.performPossibleFluidTransfer();

            // burn added fuel energy slowly (not explosive all at once burn)
            if (fuelEnergy > 0) {
                double toBurn = fuelEnergy / 50;
                toBurn = Math.max(1, toBurn);
                fuelEnergy -= toBurn;
                systemEnergy += toBurn;
                isBurning = true;
            } else {
                isBurning = false;
            }

            // drain steam into output pipes from tank valves
            // lose some heat energy to radiation
        }
    }

    public double getTemperature() {
        return (double) systemEnergy / (waterTank.getFluidAmount() + 1000) + 20;
    }

    public void addFuelEnergy(double energy) {
        this.fuelEnergy += energy;
    }

    public double getRemainingFuelEnergy() {
        return fuelEnergy;
    }

    public boolean isBurning() {
        return isBurning;
    }

    public void exhaustSteam(int amount) {
        steamTank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
    }

    public void updateSteamTankCapacity() {
        int newCapacity = waterTank.getCapacity() - waterTank.getFluidAmount() + 1000;
        int existing = steamTank.getFluidAmount();
        if (existing > newCapacity) {
            exhaustSteam(existing - newCapacity);
        }
        steamTank.setCapacity(newCapacity);
        setChanged();
    }

    public void iterateChildren() {
        // whatever.... ensure we know the blocks and numbers
        int tankCapacity = 0;
        fireBoxes = 0;
        for (BlockPos p : children) {
            ensureLoaded(level, p);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof IBoilerTankBlock tankBlock) {
                tankCapacity += tankBlock.getWaterCapacity();
            }
            if (s.getBlock() instanceof IFireBoxBlock fireBoxBlock) {
                fireBoxes++;
            }
        }
        waterTank.setCapacity(tankCapacity);
        updateSteamTankCapacity();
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
        tag.putDouble("energy", systemEnergy);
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
        tag.put("steam", steamTank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("energy"))
            systemEnergy = tag.getDouble("energy");
        if (tag.contains("masterPos"))
            masterPos = NbtUtils.readBlockPos(tag, "masterPos").get();
        if (tag.contains("children")) {
            children.clear();
            ListTag childrenTag = tag.getList("children", Tag.TAG_COMPOUND);
            for (int i = 0; i < childrenTag.size(); i++) {
                children.add(NbtUtils.readBlockPos(childrenTag.getCompound(i), "pos").get());
            }
        }
        waterTank.readFromNBT(registries, tag.getCompound("water"));
        steamTank.readFromNBT(registries, tag.getCompound("steamTank"));
    }
}