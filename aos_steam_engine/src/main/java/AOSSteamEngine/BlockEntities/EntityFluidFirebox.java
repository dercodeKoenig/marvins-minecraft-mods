package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Blocks.FluidFirebox;
import AOSSteamEngine.Config;
import AOSSteamEngine.FluidFireboxFuelRecipeManager;
import AOSSteamEngine.SteamBoiler.EntityBoilerPartBase;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.*;
import ARLib.network.INetworkTagReceiver;
import ARLib.utils.SimpleFluidContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.checkerframework.checker.nullness.qual.Nullable;

import static AOSSteamEngine.Registry.ENTITY_FLUID_FIREBOX;

public class EntityFluidFirebox extends EntityBoilerPartBase implements INetworkTagReceiver {

    GuiHandlerBlockEntity guiHandler = new GuiHandlerBlockEntity(this);
    guiModuleVerticalProgressBar heatBar;

    // only accepts fluids that have a fluid firebox fuel recipe (matched by tag or id via ItemUtils.matches)
    public FluidTank fuelTank = new FluidTank(Config.INSTANCE.Liquid_Firebox_Capacity, EntityFluidFirebox::isFuel) {
        @Override
        public void onContentsChanged() {
            setChanged();
        }
    };

    // slot 0: fluid container input (drained into the tank), slot 1: output (resulting container)
    public ItemStackHandler bucketInventory = new ItemStackHandler(2) {
        @Override
        public void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public SimpleFluidContainer fuelContainer;

    // joules per burn tick of the most recently consumed fuel recipe (recipe driven, see getBurnEnergyPerTick)
    private double currentJoulesPerBurnTick = 0;

    public EntityFluidFirebox(BlockPos pos, BlockState blockState) {
        super(ENTITY_FLUID_FIREBOX.get(), pos, blockState);
        fuelContainer = new SimpleFluidContainer(fuelTank, bucketInventory);
        makeGui();
    }

    public static boolean isFuel(FluidStack stack) {
        return FluidFireboxFuelRecipeManager.INSTANCE.getRecipe(stack) != null;
    }

    @Override
    public void iterateChildren() {
        super.iterateChildren();
        // combine fuel capacity across the multiblock: every firebox in the structure adds its share
        fuelTank.setCapacity(fireBoxes * Config.INSTANCE.Liquid_Firebox_Capacity);
    }

    public void makeGui() {
        guiHandler.modules.clear();

        guiModuleFluidTankDisplay steamDisplay = new guiModuleFluidTankDisplay(0, steamTank, 0, guiHandler, 10, 10);
        guiHandler.modules.add(steamDisplay);
        guiModuleFluidTankDisplay waterDisplay = new guiModuleFluidTankDisplay(1, waterTank, 0, guiHandler, 110, 10);
        guiHandler.modules.add(waterDisplay);
        guiHandler.modules.addAll(waterContainer.makeGuiModules(2, 130, 10, guiHandler));

        heatBar = new guiModuleVerticalProgressBar(4, guiHandler, 30, 10);
        guiHandler.modules.add(heatBar);

        guiHandler.modules.addAll(fuelContainer.makeGuiModules(5, 50, 10, guiHandler));

        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(7, 140, 100, 0, 1, guiHandler));
        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerInventoryModules(7, 80, 200, 0, 1, guiHandler));
    }

    public void tick() {
        super.tick();

        if (!level.isClientSide) {
            // sync the burning blockstate with the master firebox (same as solid firebox)
            if (!getBlockState().getValue(FluidFirebox.BURNING) && getMasterPos() != null && level.getBlockEntity(getMasterPos()) instanceof EntityFluidFirebox firebox && firebox.isBurning) {
                level.setBlock(getBlockPos(), getBlockState().setValue(FluidFirebox.BURNING, true), 3);
            }
            if (getBlockState().getValue(FluidFirebox.BURNING) && (getMasterPos() == null || (level.getBlockEntity(getMasterPos()) instanceof EntityFluidFirebox firebox && !firebox.isBurning))) {
                level.setBlock(getBlockPos(), getBlockState().setValue(FluidFirebox.BURNING, false), 3);
            }

            if (getMasterPos() != null && level.getBlockEntity(getMasterPos()) instanceof EntityFluidFirebox firebox && firebox.isBurning) {
                spawnFireParticles();
            }
        }

        if (isMaster() && !level.isClientSide) {
            guiHandler.serverTick();

            // move liquid fuel between bucket items and the fuel tank
            fuelContainer.performPossibleFluidTransfer();

            // consume liquid fuel per its recipe when the burn reserve runs low (mirrors the solid firebox)
            if (getRemainingBurnTicks() < fireBoxes * 2) {
                FluidFireboxFuelRecipeManager.FluidFireboxFuelRecipe recipe = FluidFireboxFuelRecipeManager.INSTANCE.getRecipe(fuelTank.getFluid());
                if (recipe != null) {
                    int extractAmount = Math.min(Config.INSTANCE.Liquid_Firebox_Extract_Per_Burn, fuelTank.getFluidAmount());
                    FluidStack drained = fuelTank.drain(extractAmount, IFluidHandler.FluidAction.EXECUTE);
                    if (!drained.isEmpty()) {
                        currentJoulesPerBurnTick = recipe.joulesPerTick;
                        addBurnTime(drained.getAmount() * recipe.burnTicksPerMb);
                    }
                }
            }

            // gui
            if (!guiHandler.playersTrackingGui.isEmpty()) {
                double heat = getTemperature();
                double k = 273.15;
                heatBar.setProgressAndSync((heat - k) / (Config.INSTANCE.Boiler_Target_Heat - k));
                heatBar.setHoverInfoAndSync((double) Math.round((heat - k) * 100) / 100 + "°C");
            }
        }
    }

    @Override
    public double getBurnEnergyPerTick() {
        // joules per burn tick comes from the fuel recipe of the fluid that was last consumed
        return currentJoulesPerBurnTick;
    }

    // fluid handler exposed to pipes/tanks so liquid fuel can be pumped in (SimpleFluidContainer implements IFluidHandler)
    public IFluidHandler getFuelHandler(@Nullable Direction side) {
        return fuelContainer;
    }

    public void popInventory() {
        super.popInventory();
        fuelTank.setFluid(FluidStack.EMPTY);
        fuelContainer.popItems(level, getBlockPos());
        setChanged();
    }

    @Override
    public InteractionResult interactMaster(Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer)
            guiHandler.signalOpenGui(serverPlayer, 176, 168, true);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // save the fuel container inside its own subtag so its hardcoded keys cannot collide with other fluid containers
        CompoundTag fuelTag = new CompoundTag();
        fuelContainer.saveAdditional(fuelTag, registries);
        tag.put("fluid_firebox_fuel", fuelTag);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("fluid_firebox_fuel"))
            fuelContainer.loadAdditional(tag.getCompound("fluid_firebox_fuel"), registries);
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer serverPlayer) {
        guiHandler.readServer(compoundTag);
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        guiHandler.readClient(compoundTag);
    }
}