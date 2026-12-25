package BetterResearchStation.BlockEntities;

import ARLib.gui.EmptyGuiHandler;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.ModularScreen;
import ARLib.gui.modules.*;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import ARLib.network.SimpleNetworkPacket;
import ARLib.utils.RecipePart;
import BetterResearchStation.JEI.JeiHooks;
import BetterResearchStation.Main;
import BetterResearchStation.RecipeManagement.*;
import BetterResearchStation.Items.ItemResearchBook;
import BetterResearchStation.Utils.ItemUtils;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

///  TODO: persistent scroll container offset + search

import static ARLib.gui.modules.guiModuleButton.BuiltinButtons.*;
import static BetterResearchStation.Registry.*;

public class EntityResearchStation extends EntityStationBase implements INetworkTagReceiver {

    public static final String ADVANCEMENT_SYNC_PACKET_ID = Main.MODID + "_AdvancementStatus";
    public static final Set<String> EARNED_ADVANCEMENTS = new HashSet<>();
    public static int QUILL_TICK_SPEED = 10;
    public static SimpleNetworkPacket.SimpleNetworkDataReceiver ADVANCEMENT_RECEIVER = new SimpleNetworkPacket.SimpleNetworkDataReceiver() {
        @Override
        public void readClient(String data) {
            EARNED_ADVANCEMENTS.clear();
            if (!data.isEmpty())
                for (String id : data.split(",")) EARNED_ADVANCEMENTS.add(id);
        }
    };

    public CurrentRecipe currentResearch;
    public long lastQuillTick = 0;
    public ItemStackHandler requirementsInventory;
    public ItemStackHandler inventory;
    public ItemStackHandler secondaryBookInventory = new ItemStackHandler(1) {
        @Override
        public void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem().equals(ITEM_RESEARCH_BOOK.get());
        }
    };
    public EmptyGuiHandler guiHandlerResearchView;
    public GuiHandlerBlockEntity guiHandler;
    guiModuleText infoText;
    guiModuleItemHandlerSlot researchBookSlot;
    guiModuleText requirementsText;
    guiModuleText inventoryText;
    guiModuleProgressBarHorizontal6px researchProgress;
    List<guiModuleItemHandlerSlot> requirementsInventorySlots;
    List<guiModuleItemHandlerSlot> inventorySlots;
    guiModuleButton openResearchMenuButton;
    guiModuleButton cancelResearchBtn;
    guiModuleButton syncBooksButton;

    public EntityResearchStation(BlockPos pos, BlockState state) {
        super(ENTITY_RESEARCH_STATION.get(), pos, state);

        requirementsInventory = new ItemStackHandler(16) {
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return stack;
            }

            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }
        };

        inventory = new ItemStackHandler(16) {
            @Override
            public void onContentsChanged(int slot) {
                setChanged();
            }
        };

        makeGui();
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntityResearchStation) t).tick();
    }

    // server -> client: which of the advancements our researches gate on has this player completed
    public static void pushAdvancementStatus(ServerPlayer player) {
        Set<String> relevant = new HashSet<>();
        for (String id : ResearchRecipeManager.all()) {
            ResearchRecipe recipe = ResearchRecipeManager.get(id);
            if (recipe != null) relevant.addAll(recipe.requiredAdvancements);
        }
        Set<String> earned = new HashSet<>();
        for (String advId : relevant) {
            AdvancementHolder holder = player.server.getAdvancements().get(ResourceLocation.parse(advId));
            if (holder != null && player.getAdvancements().getOrStartProgress(holder).isDone()) earned.add(advId);
        }
        PacketDistributor.sendToPlayer(player, new SimpleNetworkPacket(ADVANCEMENT_SYNC_PACKET_ID, String.join(",", earned)));
    }

    void makeResearchViewGui(ItemStack book, String selectedId) {

        guiHandlerResearchView.modules.clear();
        guiHandlerResearchView.modules.add(new guiModuleImage(guiHandlerResearchView, 0, 0, 380, 250, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/book_background.png"), 288, 180));

        guiModuleScrollContainer researchViewContainer = new guiModuleScrollContainer(new LinkedList<>(), 0x20000000, guiHandlerResearchView, 23, 28, 145, 189);
        guiHandlerResearchView.modules.add(researchViewContainer);

        int id = 0;
        int py = 0;
        // add available researches
        for (String researchId : ResearchRecipeManager.all()) {
            if (!ItemResearchBook.isResearchComplete(researchId, book)) {
                if (ItemResearchBook.hasDependenciesFilledForResearch(researchId, book)) {
                    ResearchRecipe r = ResearchRecipeManager.get(researchId);
                    guiModuleButton selectBtn = new guiModuleDefaultButton(id++, r.name, guiHandlerResearchView, 2, 5 + py * 20, 140, 14) {
                        public void onButtonClicked() {
                            makeResearchViewGui(book, researchId);
                        }
                    };
                    researchViewContainer.modules.add(selectBtn);
                    py++;
                }
            }
        }
        // add unavailable researches that are about to become available
        for (String researchId : ResearchRecipeManager.all()) {
            if (!ItemResearchBook.isResearchComplete(researchId, book)) {
                if (!ItemResearchBook.hasDependenciesFilledForResearch(researchId, book) && ItemResearchBook.hasDependenciesFilledForViewing(researchId, book)) {
                    ResearchRecipe r = ResearchRecipeManager.get(researchId);
                    guiModuleButton selectBtn = new guiModuleDefaultButton(id++, r.name, guiHandlerResearchView, 2, 5 + py * 20, 140, 14) {
                        public void onButtonClicked() {
                            makeResearchViewGui(book, researchId);
                        }
                    };
                    researchViewContainer.modules.add(selectBtn);
                    py++;
                }
            }
        }

        guiModuleScrollContainer detailsContainer = new guiModuleScrollContainer(new LinkedList<>(), 0x20000000, guiHandlerResearchView, 212, 28, 145, 189);
        guiHandlerResearchView.modules.add(detailsContainer);

        if (selectedId != null) {
            ResearchRecipe selected = ResearchRecipeManager.get(selectedId);
            if (selected != null) {
                int baseX = 5;
                int baseY = 30;

                //title
                detailsContainer.modules.add(new guiModuleText(id++, selected.name, guiHandlerResearchView, baseX, baseY - 25, 0xFF000000, false));

                //unlocked items
                detailsContainer.modules.add(new guiModuleText(id++, "Unlocked Items:", guiHandlerResearchView, baseX, baseY - 15, 0xFF000000, false));

                int itemsInRow = 5;
                int n = 0;
                for (String craftingId : CraftingRecipeManager.all()) {
                    CraftingRecipe r = CraftingRecipeManager.get(craftingId);
                    int x = n % itemsInRow * 20 + baseX;
                    int y = n / itemsInRow * 20 + baseY;
                    if (r.dependency != null && r.dependency.equals(selectedId)) {
                        detailsContainer.modules.add(new guiModuleItemPreview(guiHandlerResearchView, x, y, r.getItem().copyWithCount(1)));
                        n++;
                    }
                }

                // requirements
                int ty = 30 + n / itemsInRow * 18 + baseY;
                detailsContainer.modules.add(new guiModuleText(id++, "requirements:", guiHandlerResearchView, baseX, ty, 0xFF000000, false));
                ty += 10;

                n = 0;
                for (RecipePart r : selected.requirements) {
                    int x = n % itemsInRow * 22 + baseX;
                    int y = n / itemsInRow * 22 + ty;
                    int slotSize = 18;
                    detailsContainer.modules.add(new guiModuleImage(guiHandlerResearchView, x - 1, y - 1, slotSize + 2, slotSize + 2, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/slot.png"), slotSize, slotSize));
                    detailsContainer.modules.add(new guiModuleItemPreview(guiHandlerResearchView, x, y, ARLib.utils.ItemUtils.getItemStackFromIdOrTag(r.id, r.amount, level.registryAccess())));
                    n++;
                }
                ty += (n / itemsInRow + 1) * 22;

                // only shown when the recipe gates on a researcher being present
                if (selected.requiresResearcher) {
                    detailsContainer.modules.add(new guiModuleText(id++, "researcher required", guiHandlerResearchView, baseX, ty + 3, 0xFF000000, false));
                    ty += 15;
                }

                // missing advancement requirements for the viewing player
                boolean hasMissingAdv = false;
                for (String advId : selected.requiredAdvancements) {
                    if (!EARNED_ADVANCEMENTS.contains(advId)) {
                        hasMissingAdv = true;
                        // advancements might not be sent to client so client can not translate. but once send it should work
                        String label = "???";
                        AdvancementHolder holder = Minecraft.getInstance().getConnection().getAdvancements().get(ResourceLocation.parse(advId));
                        if (holder != null)
                            label = holder.value().display().map(d -> d.getTitle().getString()).orElse(advId);
                        detailsContainer.modules.add(new guiModuleText(id++, "Adv: " + label, guiHandlerResearchView, baseX, ty + 3, 0xFF000000, false));
                        ty += 10;
                    }
                }

                for (String r : selected.dependencies) {
                    if (!ItemResearchBook.isResearchComplete(r, book)) {
                        detailsContainer.modules.add(new guiModuleText(id++, ResearchRecipeManager.get(r).name, guiHandlerResearchView, baseX, ty + 3, 0xFF000000, false));
                        guiModuleButton btn1 = new guiModuleButton(id++, "?", guiHandlerResearchView, baseX + 120, ty, 12, 12, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/btn.png"), 10, 10) {
                            @Override
                            public void onButtonClicked() {
                                makeResearchViewGui(book, r);
                            }
                        };
                        btn1.color = 0xFFFFFFFF;
                        detailsContainer.modules.add(btn1);
                        ty += 13;
                    }
                }

                ty += 10;
                if (ItemResearchBook.hasDependenciesFilledForResearch(selectedId, book) && !hasMissingAdv) {
                    guiModuleButton startResearchBtn = new guiModuleDefaultButton(id++, "research", guiHandlerResearchView, baseX, ty, 135, 16) {
                        @Override
                        public void onButtonClicked() {
                            CompoundTag info = new CompoundTag();
                            info.putString("start_research", selectedId);
                            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityResearchStation.this, info));
                            if (guiHandlerResearchView.screen instanceof ModularScreen m) m.onClose();
                        }
                    };
                    detailsContainer.modules.add(startResearchBtn);
                }
            }
        }

        if (guiHandlerResearchView.screen instanceof ModularScreen m) m.calculateGuiOffsetAndNotifyModules();
    }

    public void makeGui() {

        guiHandler = new GuiHandlerBlockEntity(this);
        guiHandlerResearchView = new EmptyGuiHandler() {
            public void onGuiClose() {
                EntityResearchStation.this.openGui();
            }
        };

        guiModuleText title = new guiModuleText(0, "Research Station", guiHandler, 5, 5, 0xff000000, false);
        guiHandler.modules.add(title);

        infoText = new guiModuleText(1, "", guiHandler, 10, 140, 0xff000000, false);
        guiHandler.modules.add(infoText);

        researchBookSlot = new guiModuleItemHandlerSlot(5, researchBookInventory, 0, 0, 1, guiHandler, 170, 118);
        guiHandler.modules.add(researchBookSlot);
        guiModuleItemHandlerSlot secondaryBookSlot = new guiModuleItemHandlerSlot(12, secondaryBookInventory, 0, 0, 1, guiHandler, 152, 118);
        guiHandler.modules.add(secondaryBookSlot);
        guiModuleItemPreview researchBookIcon = new guiModuleItemPreview(guiHandler, 132, 118, new ItemStack(ITEM_RESEARCH_BOOK.get(), 1));
        guiHandler.modules.add(researchBookIcon);

        researchProgress = new guiModuleProgressBarHorizontal6px(6, 0xffffffff, guiHandler, 10, 153);
        guiHandler.modules.add(researchProgress);

        inventoryText = new guiModuleText(7, "Inventory", guiHandler, 10, 20, 0xff000000, false);
        guiHandler.modules.add(inventoryText);

        requirementsText = new guiModuleText(8, "Requirements", guiHandler, 110, 20, 0xff000000, false);
        guiHandler.modules.add(requirementsText);

        openResearchMenuButton = new guiModuleButton(10, "research", guiHandler, 10, 119, 60, 16, BTN_BLACK, BTN_W, BTN_H) {
            @Override
            public void onButtonClicked() {
                ItemStack book = researchBookSlot.client_getItemStackToRender();
                if (!book.isEmpty()) {
                    makeResearchViewGui(book, null);
                    guiHandlerResearchView.openGui(380, 250, false);
                }
            }
        };
        openResearchMenuButton.color = 0xffffffff;
        guiHandler.modules.add(openResearchMenuButton);

        syncBooksButton = new guiModuleButton(13, "sync", guiHandler, 80, 119, 50, 16, BTN_BLACK, BTN_W, BTN_H) {
            @Override
            public void onButtonClicked() {
                CompoundTag info = new CompoundTag();
                info.putString("sync_books", "");
                PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityResearchStation.this, info));
            }
        };
        syncBooksButton.color = 0xffffffff;
        guiHandler.modules.add(syncBooksButton);

        cancelResearchBtn = new guiModuleButton(11, "x", guiHandler, 171, 138, 16, 16, BTN_BLACK, BTN_W, BTN_H);
        cancelResearchBtn.color = 0xffffffff;
        guiHandler.modules.add(cancelResearchBtn);

        inventorySlots = new ArrayList<>();
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                int targetSlot = x + y * 4;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(100 + targetSlot, inventory, targetSlot, 0, 1, guiHandler, 10 + 20 * x, 35 + 20 * y);
                guiHandler.modules.add(slot);
                inventorySlots.add(slot);
            }
        }

        requirementsInventorySlots = new ArrayList<>();
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                int targetSlot = x + y * 4;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(200 + targetSlot, requirementsInventory, targetSlot, -1, -1, guiHandler, 110 + 20 * x, 35 + 20 * y){
                    @Override
                    public void client_onMouseClick(double mx, double my, int button) {
                        ItemStack current = client_getItemStackToRender();
                        if (this.isEnabled && !current.isEmpty() && this.isMouseOver(mx, my, this.onGuiX, this.onGuiY, this.w, this.h) && ModList.get().isLoaded("jei")) {
                            JeiHooks.openHowToObtain(current);
                        }
                    }
                };
                guiHandler.modules.add(slot);
                requirementsInventorySlots.add(slot);
            }
        }

        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(17, 172, 1000, 1, 0, guiHandler));
    }

    public List<ItemStack> getRequirementsItems() {
        if (currentResearch == null) return new LinkedList<>();
        return ItemUtils.toDisplayStacks(currentResearch.inputChain, level.getGameTime(), level.registryAccess());
    }

    public void updateGui(ItemStack researchBook) {
        if (!guiHandler.playersTrackingGui.isEmpty()) {

            List<ItemStack> requirements = getRequirementsItems();
            for (int i = 0; i < requirementsInventory.getSlots(); i++) {
                if (i < requirements.size()) requirementsInventory.setStackInSlot(i, requirements.get(i));
                else requirementsInventory.setStackInSlot(i, ItemStack.EMPTY);
            }

            if (currentResearch != null) {
                int itemsMissing = 0;
                int itemsCollected = 0;
                for (RecipePart r : currentResearch.inputChain)
                    itemsMissing += r.amount;
                for (ItemStack r : currentResearch.collectedItems)
                    itemsCollected += r.getCount();
                int total = itemsCollected + itemsMissing;
                researchProgress.setProgressAndSync((double) itemsCollected / total);
            }
            researchProgress.setIsEnabledAndBroadcastUpdate(currentResearch != null);
            cancelResearchBtn.setIsEnabledAndBroadcastUpdate(currentResearch != null);
            syncBooksButton.setIsEnabledAndBroadcastUpdate(!secondaryBookInventory.getStackInSlot(0).isEmpty());

            if (customInfoTimeout > 0) infoText.setTextAndSync(customInfoString);
            else if (researchBook.isEmpty()) infoText.setTextAndSync("missing research book");
            else if (currentResearch != null)
                infoText.setTextAndSync("Research: " + ResearchRecipeManager.get(currentResearch.id).name);
            else infoText.setTextAndSync("idle");
        }
    }

    public boolean quillAdvance(Player player) {
        if (level.isClientSide) return false;
        long now = level.getGameTime();
        if (now - lastQuillTick < QUILL_TICK_SPEED) return false;
        lastQuillTick = now;
        if (currentResearch == null) return false;
        ResearchRecipe recipe = ResearchRecipeManager.get(currentResearch.id);
        if (recipe == null || recipe.requiresResearcher) return false;
        CurrentRecipe c = currentResearch;
        if (c.inputChain.isEmpty()) {
            CompleteReserch();
            player.displayClientMessage(Component.literal("Research complete!"), true);
            return true;
        }
        RecipePart required = c.inputChain.getFirst();
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && ARLib.utils.ItemUtils.matches(required.id, stack)) {
                inventory.extractItem(i, 1, false);
                required.amount--;
                if (required.amount <= 0) c.inputChain.removeFirst();
                c.addCollectedItem(stack.copyWithCount(1));
                setChanged();
                player.displayClientMessage(Component.literal("Research: " + c.progressPercent() + "%"), true);
                return true;
            }
        }
        player.displayClientMessage(Component.literal("Missing input item"), true);
        return false;
    }

    private boolean hasRequiredAdvancements(ServerPlayer player, ResearchRecipe recipe) {
        for (String advId : recipe.requiredAdvancements) {
            AdvancementHolder holder = player.server.getAdvancements().get(ResourceLocation.parse(advId));
            if (holder == null || !player.getAdvancements().getOrStartProgress(holder).isDone()) {
                return false;
            }
        }
        return true;
    }

    public void syncBooks() {
        ItemStack primary = researchBookInventory.getStackInSlot(0);
        ItemStack secondary = secondaryBookInventory.getStackInSlot(0);
        Set<String> union = new HashSet<>();
        for (String id : ResearchRecipeManager.all()) {
            if (ItemResearchBook.isResearchComplete(id, primary) || ItemResearchBook.isResearchComplete(id, secondary))
                union.add(id);
        }
        for (String id : union) {
            ItemResearchBook.setResearchComplete(id, primary);
            ItemResearchBook.setResearchComplete(id, secondary);
        }
        setChanged();
    }

    public void CompleteReserch() {
        ItemStack book = researchBookInventory.getStackInSlot(0);
        ItemResearchBook.setResearchComplete(currentResearch.id, book);
        currentResearch = null;
        if (level instanceof ServerLevel serverLevel) {
            double baseX = getBlockPos().getX() + 0.5;
            double baseY = getBlockPos().getY() + 1.2; // just above the block
            double baseZ = getBlockPos().getZ() + 0.5;

            ItemStack fireworkStack = new ItemStack(Items.FIREWORK_ROCKET);

            FireworkExplosion explosion = new FireworkExplosion(FireworkExplosion.Shape.SMALL_BALL, IntList.of(0x00FFFF, 0xFF00FF), IntList.of(0xFFFFFF), false, true);
            fireworkStack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));

            double offsetX = (serverLevel.random.nextDouble() - 0.5) * 0.6;
            double offsetZ = (serverLevel.random.nextDouble() - 0.5) * 0.6;

            FireworkRocketEntity firework = new FireworkRocketEntity(serverLevel, baseX + offsetX, baseY, baseZ + offsetZ, fireworkStack);
            serverLevel.addFreshEntity(firework);
        }
    }

    @Override
    public boolean hasWorkForNpc() {
        return currentResearch != null;
    }

    public void tick() {
        super.tick();
        if (!level.isClientSide) {
            guiHandler.serverTick();
            ItemStack researchBook = researchBookInventory.getStackInSlot(0);
            updateGui(researchBook);

            if (currentResearch != null && !ItemResearchBook.hasDependenciesFilledForResearch(currentResearch.id, researchBook)) {
                currentResearch = null;
            }
            if (currentResearch != null && ItemResearchBook.isResearchComplete(currentResearch.id, researchBook)) {
                currentResearch = null;
            }
            if (researchBook.isEmpty()) {
                currentResearch = null;
            }

            // transfer book to main slot always
            if (researchBookInventory.getStackInSlot(0).isEmpty() && !secondaryBookInventory.getStackInSlot(0).isEmpty()) {
                ItemStack book = secondaryBookInventory.getStackInSlot(0);
                researchBookInventory.setStackInSlot(0, book);
                secondaryBookInventory.setStackInSlot(0, ItemStack.EMPTY);
                setChanged();
            }
        }
    }

    @Override
    public void readServer(CompoundTag tag, ServerPlayer player) {
        guiHandler.readServer(tag);
        if (tag.contains("start_research")) {
            String id = tag.getString("start_research");
            ResearchRecipe recipe = ResearchRecipeManager.get(id);
            if (recipe != null && hasRequiredAdvancements(player, recipe)) {
                ItemStack researchBook = researchBookInventory.getStackInSlot(0);
                currentResearch = ItemResearchBook.getSavedCurrentRecipeFor(id, researchBook, level.registryAccess());
                if (currentResearch == null) {
                    currentResearch = new CurrentRecipe(id);
                    currentResearch.restartForResearch();
                }
                setChanged();
            }
        }
        if (tag.contains("sync_books")) syncBooks();
        if (tag.contains("guiButtonClick")) {
            int btn = tag.getInt("guiButtonClick");
            if (btn == 11) {
                // stop research
                currentResearch = null;
            }
            setChanged();
        }
    }

    @Override
    public void readClient(CompoundTag tag) {
        guiHandler.readClient(tag);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (currentResearch != null) {
            // save progress into research book so on abort & resume you dont need to recollect all items
            // in save / load we only save the id and restore recipe directly from book
            ItemResearchBook.saveCurrentRecipe(currentResearch, researchBookInventory.getStackInSlot(0), level.registryAccess());
        }
    }

    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.put("secondaryBookInventory", secondaryBookInventory.serializeNBT(registries));
        if (currentResearch != null)
            tag.putString("currentResearch", currentResearch.id);
    }

    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        secondaryBookInventory.deserializeNBT(registries, tag.getCompound("secondaryBookInventory"));
        if (tag.contains("currentResearch"))
            currentResearch = ItemResearchBook.getSavedCurrentRecipeFor(tag.getString("currentResearch"), researchBookInventory.getStackInSlot(0), registries);
    }

    public void popInventory() {
        for (int i = 0; i < inventory.getSlots(); i++) {
            Block.popResource(level, getBlockPos(), inventory.getStackInSlot(i));
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
        Block.popResource(level, getBlockPos(), researchBookInventory.getStackInSlot(0));
        researchBookInventory.setStackInSlot(0, ItemStack.EMPTY);
        Block.popResource(level, getBlockPos(), secondaryBookInventory.getStackInSlot(0));
        secondaryBookInventory.setStackInSlot(0, ItemStack.EMPTY);
        setChanged();
    }

    public void openGui() {
        if (!level.isClientSide) return;
        makeGui();
        guiHandler.openGui(200, 200, true);
    }
}