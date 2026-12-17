package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Blocks.IBoilerTankBlock;
import AOSSteamEngine.Blocks.SolidFirebox;
import AOSSteamEngine.Config;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.*;
import ARLib.network.INetworkTagReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

import static AOSSteamEngine.Registry.ENTITY_SOLID_FIREBOX;
import static AOSSteamEngine.Registry.SOLID_FIREBOX;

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
        guiModuleFluidTankDisplay waterDisplay = new guiModuleFluidTankDisplay(1, waterTank, 0, guiHandler, 110, 10);
        guiHandler.modules.add(waterDisplay);
        guiHandler.modules.addAll(waterContainer.makeGuiModules(2, 130, 10, guiHandler));

        heatBar = new guiModuleVerticalProgressBar(4, guiHandler, 30, 10);
        guiHandler.modules.add(heatBar);

        for (int i = 0; i < 3; i++) {
            guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(10 + i, inventory, i, 1, 0, guiHandler, 50, 10 + 18 * i);
            guiHandler.modules.add(slot);
        }

        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(7, 140, 100, 0, 1, guiHandler));
        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerInventoryModules(7, 80, 200, 0, 1, guiHandler));
    }

    public void spawnFireParticles() {
        if(Math.random() < 0.75)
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

    public void tick() {
        super.tick();

        if (!level.isClientSide) {
            if (!getBlockState().getValue(SolidFirebox.BURNING) && getMasterPos() != null && level.getBlockEntity(getMasterPos()) instanceof EntitySolidFirebox firebox && firebox.isBurning) {
                level.setBlock(getBlockPos(), getBlockState().setValue(SolidFirebox.BURNING, true), 3);
            }
            if (getBlockState().getValue(SolidFirebox.BURNING) && (getMasterPos() == null || (level.getBlockEntity(getMasterPos()) instanceof EntitySolidFirebox firebox && !firebox.isBurning))) {
                level.setBlock(getBlockPos(), getBlockState().setValue(SolidFirebox.BURNING, false), 3);
            }

            if (getMasterPos() != null && level.getBlockEntity(getMasterPos()) instanceof EntitySolidFirebox firebox) {
                if (firebox.isBurning) {
                    spawnFireParticles();
                }
            }
        }

        if (isMaster() && !level.isClientSide) {
            guiHandler.serverTick();

            if (getRemainingBurnTicks() < fireBoxes * 2) {
                ItemStack fuelItem = inventory.extractItem(0, 1, false);
                int burnTime = fuelItem.getBurnTime(null);
                addBurnTime(burnTime * Config.INSTANCE.Solid_Burn_Time_Multiplier);
            }

            // move fuel up in slot
            for (int i = 1; i < inventory.getSlots(); i++) {
                ItemStack canExtract = inventory.extractItem(i, 1, true);
                ItemStack notInserted = inventory.insertItem(i - 1, canExtract, true);
                if (notInserted.isEmpty())
                    inventory.insertItem(i - 1, inventory.extractItem(i, 1, false), false);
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

    public void popInventory() {
        super.popInventory();
        for (int i = 0; i < inventory.getSlots(); i++) {
            Block.popResource(level, getBlockPos(), inventory.getStackInSlot(i).copy());
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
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
