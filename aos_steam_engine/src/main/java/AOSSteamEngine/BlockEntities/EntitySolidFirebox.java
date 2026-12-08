package AOSSteamEngine.BlockEntities;

import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.guiModuleFluidTankDisplay;
import ARLib.gui.modules.guiModuleItemHandlerSlot;
import ARLib.gui.modules.guiModulePlayerInventorySlot;
import ARLib.gui.modules.guiModuleVerticalProgressBar;
import ARLib.network.INetworkTagReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;

import static AOSSteamEngine.Registry.ENTITY_SOLID_FIREBOX;

public class EntitySolidFirebox extends EntityBoilerPartBase implements INetworkTagReceiver {

    GuiHandlerBlockEntity guiHandler = new GuiHandlerBlockEntity(this);
    guiModuleVerticalProgressBar heatBar;
    ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        public void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getBurnTime(null) > 0;
        }
    };

    public EntitySolidFirebox(BlockPos pos, BlockState blockState) {
        super(ENTITY_SOLID_FIREBOX.get(), pos, blockState);
        makeGui();
    }

    public void makeGui() {
        guiHandler.modules.clear();

        guiModuleFluidTankDisplay steamDisplay = new guiModuleFluidTankDisplay(0, steamTank, 0, guiHandler, 10, 10);
        guiHandler.modules.add(steamDisplay);
        guiHandler.modules.addAll(waterContainer.makeGuiModules(1, 130, 10, guiHandler));

        heatBar = new guiModuleVerticalProgressBar(3, guiHandler, 30, 10);
        guiHandler.modules.add(heatBar);

        for (int i = 0; i < 3; i++) {
            guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(10 + i, inventory, i, 1, 0, guiHandler, 50, 10 + 20 * i);
            guiHandler.modules.add(slot);
        }

        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(7, 140, 100, 0, 1, guiHandler));
        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerInventoryModules(7, 80, 200, 0, 1, guiHandler));
    }

    public void tick() {
        super.tick();
        if (isMaster() && !level.isClientSide) {
            guiHandler.serverTick();
            double maxHeat = 200;
            double heat = getTemperature();

            // burn new fuel
            double maxFuelEnergy = 200 * fireBoxes;
            if(getRemainingFuelEnergy() < maxFuelEnergy){
                ItemStack item = inventory.extractItem(0, 1, false);
                int burnTime = item.getBurnTime(null);
                addFuelEnergy(burnTime * 30);
            }

            // move fuel up in slot
            for (int i = 1; i < inventory.getSlots(); i++) {
                ItemStack canExtract = inventory.extractItem(i, 1, true);
                ItemStack notInserted = inventory.insertItem(i-1, canExtract, true);
                if(notInserted.isEmpty())
                    inventory.insertItem(i-1, inventory.extractItem(i, 1, false), false);
            }

            // gui
            if (!guiHandler.playersTrackingGui.isEmpty()) {
                heatBar.setProgressAndSync(heat / maxHeat);
                heatBar.setHoverInfoAndSync(heat + "°C");
            }
        }
    }

    public void popInventory() {
        waterTank.setFluid(FluidStack.EMPTY);
        steamTank.setFluid(FluidStack.EMPTY);
        for (int i = 0; i < inventory.getSlots(); i++) {
            Block.popResource(level, getBlockPos(), inventory.getStackInSlot(i).copy());
            inventory.setStackInSlot(0, ItemStack.EMPTY);
        }
        waterContainer.popItems(level, getBlockPos());
        setChanged();
    }

    @Override
    public InteractionResult interactMaster(Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer)
            guiHandler.signalOpenGui(serverPlayer, 176, 168, true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void iterateChildren() {
        super.iterateChildren();
    }

    @Override
    public void setMasterPos(@Nullable BlockPos pos) {
        super.setMasterPos(pos);
        popInventory();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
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
