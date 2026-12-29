package BetterResearchStation.BlockEntities;

import ARLib.gui.EmptyGuiHandler;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.ModularScreen;
import ARLib.gui.modules.*;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import ARLib.utils.InventoryUtils;
import ARLib.utils.RecipePart;
import BetterResearchStation.JEI.JeiHooks;
import BetterResearchStation.Main;
import BetterResearchStation.RecipeManagement.*;
import BetterResearchStation.Items.ItemResearchBook;
import BetterResearchStation.Utils.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.*;

import static ARLib.gui.modules.guiModuleButton.BuiltinButtons.*;
import static BetterResearchStation.Registry.*;

public class EntityEngineeringStation extends EntityStationBase implements INetworkTagReceiver {

    public List<CurrentCraftingRecipe> currentCraftingQueue;
    public ItemStackHandler requirementsInventory;
    public ItemStackHandler craftingQueueInventory;
    public ItemStackHandler inventory;

    public EmptyGuiHandler guiHandlerCraftingView;
    public GuiHandlerBlockEntity guiHandler;
    guiModuleText infoText;
    guiModuleItemHandlerSlot researchBookSlot;
    guiModuleText craftQueueText;
    guiModuleText requirementsText;
    guiModuleText inventoryText;
    guiModuleProgressBarHorizontal6px craftingProgress;
    List<guiModuleItemHandlerSlot> requirementsInventorySlots;
    List<guiModuleItemHandlerSlot> craftingQueueInventorySlots;
    List<guiModuleItemHandlerSlot> inventorySlots;
    guiModuleButton openCraftingMenuButton;
    guiModuleText pendingOrdersText;
    String selectedForCraftingId;

    private List<ItemStack> creativeTabItems = null;
    private double guiScrollOffset = 0;

    public EntityEngineeringStation(BlockPos pos, BlockState state) {
        super(ENTITY_ENGINEERING_STATION.get(), pos, state);

        requirementsInventory = new ItemStackHandler(9) {
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return stack;
            }

            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }
        };

        inventory = new ItemStackHandler(9) {
            @Override
            public void onContentsChanged(int slot) {
                setChanged();
                sendUpdateTag(null);
            }
        };

        craftingQueueInventory = new ItemStackHandler(8) {
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return stack;
            }

            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }
        };

        currentCraftingQueue = new LinkedList<>();

        makeGui();
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntityEngineeringStation) t).tick();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level.isClientSide) {
            CompoundTag info = new CompoundTag();
            info.put("client_onLoad", new CompoundTag());
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, info));
        }
    }

    void requestOrderAmountForCraftingGui(String id) {
        CompoundTag info = new CompoundTag();
        info.putString("request_order_amount", id);
        PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityEngineeringStation.this, info));
    }

    public List<ItemStack> getCreativeTabItems() {
        if (creativeTabItems != null)
            return creativeTabItems;
        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, false, level.registryAccess());
        creativeTabItems = new ArrayList<>(CreativeModeTabs.searchTab().getDisplayItems());
        return creativeTabItems;
    }

    void makeCraftingViewGui(ItemStack book, String selectedId) {
        selectedForCraftingId = selectedId;

        guiHandlerCraftingView.modules.clear();
        guiHandlerCraftingView.modules.add(new guiModuleImage(guiHandlerCraftingView, 0, 0, 380, 250, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/book_background.png"), 288, 180));

        guiModuleScrollContainer itemSlotContainer = new guiModuleScrollContainer(new LinkedList<>(), 0x20000000, guiHandlerCraftingView, 23, 28, 145, 189) {
            @Override
            public void client_onMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
                super.client_onMouseScrolled(mouseX, mouseY, scrollX, scrollY);
                guiScrollOffset = this.scrollOffset;
            }
        };
        guiHandlerCraftingView.modules.add(itemSlotContainer);

        int id = 0;

        // item -> position in creative tab
        List<ItemStack> creativeTabItems = getCreativeTabItems();
        Map<Item, Integer> creativeOrder = new HashMap<>();
        for (int i = 0; i < creativeTabItems.size(); i++) {
            creativeOrder.putIfAbsent(creativeTabItems.get(i).getItem(), i);
        }

        // collect unlocked recipes
        List<CraftingRecipe> recipes = new ArrayList<>();
        for (String recipeId : CraftingRecipeManager.all()) {
            if (ItemResearchBook.isUnlockedForCrafting(recipeId, book)) {
                recipes.add(CraftingRecipeManager.get(recipeId));
            }
        }

        // sort by group id, then creative tab order
        recipes.sort(Comparator
                .<CraftingRecipe>comparingInt(r -> r.groupId)
                .thenComparingInt(r -> creativeOrder.getOrDefault(r.getItem().getItem(), Integer.MAX_VALUE)));

        // place slots
        final int slotSize = 18;
        final int groupGap = 8;
        {
            final int numXSlots = 8;
            int xBase = 0;
            int y = 5;
            int column = 0;
            CraftingRecipe previous = null;

            for (CraftingRecipe r : recipes) {
                if (previous != null && r.groupId != previous.groupId) {
                    // new group: new line plus gap
                    column = 0;
                    y += slotSize + groupGap;
                } else if (column == numXSlots) {
                    // same group: normal line wrap
                    column = 0;
                    y += slotSize;
                }

                int x = xBase + column * slotSize;

                guiModuleItemPreview preview = new guiModuleItemPreview(guiHandlerCraftingView, x, y, r.getItem().copyWithCount(1));
                guiModuleImage slot = new guiModuleImage(guiHandlerCraftingView, x, y, slotSize, slotSize, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/slot.png"), slotSize, slotSize) {
                    @Override
                    public void client_onMouseClick(double mx, double my, int button) {
                        if (this.isEnabled && this.isMouseOver(mx, my, this.onGuiX, this.onGuiY, this.w, this.h)) {
                            makeCraftingViewGui(book, r.id);
                        }
                    }
                };
                itemSlotContainer.modules.add(slot);
                itemSlotContainer.modules.add(preview);

                column++;
                previous = r;
            }
        }

        guiModuleScrollContainer detailsContainer = new guiModuleScrollContainer(new LinkedList<>(), 0x20000000, guiHandlerCraftingView, 212, 28, 145, 189);
        guiHandlerCraftingView.modules.add(detailsContainer);

        if (selectedId != null) {
            CraftingRecipe selected = CraftingRecipeManager.get(selectedId);
            if (selected != null) {
                requestOrderAmountForCraftingGui(selectedId);

                int baseX = 5;
                int baseY = 25;

                //title
                ItemStack selectedItem = selected.getItem();
                detailsContainer.modules.add(new guiModuleText(id++, selectedItem.getItem().getName(selectedItem).getString() + (selectedItem.getCount() > 1 ? (" x" + selectedItem.getCount()) : ""), guiHandlerCraftingView, baseX, baseY - 20, 0xFF000000, false));

                // requirements
                int ty = baseY;
                detailsContainer.modules.add(new guiModuleText(id++, "requirements:", guiHandlerCraftingView, baseX, ty, 0xFF000000, false));
                ty += 10;

                int n = 0;
                int itemsInRow = 5;
                for (RecipePart r : selected.requirements) {
                    int x = n % itemsInRow * 22 + baseX;
                    int y = n / itemsInRow * 22 + ty;
                    detailsContainer.modules.add(new guiModuleImage(guiHandlerCraftingView, x - 1, y - 1, slotSize + 2, slotSize + 2, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/slot.png"), slotSize, slotSize));
                    detailsContainer.modules.add(new guiModuleItemPreview(guiHandlerCraftingView, x, y, ARLib.utils.ItemUtils.getItemStackFromIdOrTag(r.id, r.amount, level.registryAccess())));
                    n++;
                }
                ty += (n / itemsInRow + 1) * 22;

                // only shown when the recipe gates on a researcher being present
                if (selected.requiresResearcher) {
                    detailsContainer.modules.add(new guiModuleText(id++, "researcher required", guiHandlerCraftingView, baseX, ty + 3, 0xFF000000, false));
                    ty += 15;
                }

                ty += 10;
                guiModuleButton craftBtn = new guiModuleButton(id++, "+", guiHandlerCraftingView, baseX, ty, 50, 16, BTN_BLACK, BTN_W, BTN_H) {
                    @Override
                    public void onButtonClicked() {
                        CompoundTag info = new CompoundTag();
                        info.putString("add_queue", selectedId);
                        PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityEngineeringStation.this, info));
                        requestOrderAmountForCraftingGui(selectedId);
                    }
                };
                detailsContainer.modules.add(craftBtn);
                guiModuleButton removeCraftBtn = new guiModuleButton(id++, "-", guiHandlerCraftingView, baseX + 60, ty, 50, 16, BTN_BLACK, BTN_W, BTN_H) {
                    @Override
                    public void onButtonClicked() {
                        CompoundTag info = new CompoundTag();
                        info.putString("remove_queue", selectedId);
                        PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityEngineeringStation.this, info));
                        requestOrderAmountForCraftingGui(selectedId);
                    }
                };
                detailsContainer.modules.add(removeCraftBtn);

                ty += 20;
                guiModuleButton craftBtnBatch = new guiModuleButton(id++, "+16", guiHandlerCraftingView, baseX, ty, 50, 16, BTN_BLACK, BTN_W, BTN_H) {
                    @Override
                    public void onButtonClicked() {
                        CompoundTag info = new CompoundTag();
                        info.putString("add_queue", selectedId);
                        for (int i = 0; i < 16; i++)
                            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityEngineeringStation.this, info));
                        requestOrderAmountForCraftingGui(selectedId);
                    }
                };
                detailsContainer.modules.add(craftBtnBatch);
                guiModuleButton removeCraftBtnBatch = new guiModuleButton(id++, "-16", guiHandlerCraftingView, baseX + 60, ty, 50, 16, BTN_BLACK, BTN_W, BTN_H) {
                    @Override
                    public void onButtonClicked() {
                        CompoundTag info = new CompoundTag();
                        info.putString("remove_queue", selectedId);
                        for (int i = 0; i < 16; i++)
                            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityEngineeringStation.this, info));
                        requestOrderAmountForCraftingGui(selectedId);
                    }
                };
                detailsContainer.modules.add(removeCraftBtnBatch);

                craftBtnBatch.color = 0xffffffff;
                craftBtn.color = 0xffffffff;
                removeCraftBtnBatch.color = 0xffffffff;
                removeCraftBtn.color = 0xffffffff;

                ty += 20;
                pendingOrdersText = new guiModuleText(id++, "", guiHandlerCraftingView, baseX, ty, 0xff000000, false);
                detailsContainer.modules.add(pendingOrdersText);
            }
        }
        itemSlotContainer.updateScrollOffset(guiScrollOffset);

        if (guiHandlerCraftingView.screen instanceof ModularScreen m) m.calculateGuiOffsetAndNotifyModules();
    }

    public void makeGui() {

        guiHandler = new GuiHandlerBlockEntity(this);
        guiHandlerCraftingView = new EmptyGuiHandler() {
            @Override
            public void onGuiClientTick(Player p) {
                if (level.getGameTime() % 20 == 0 && selectedForCraftingId != null) {
                    requestOrderAmountForCraftingGui(selectedForCraftingId);
                }
            }

            @Override
            public void onGuiClose() {
                EntityEngineeringStation.this.openGui();
            }
        };

        guiModuleText title = new guiModuleText(0, "Engineering Station", guiHandler, 5, 5, 0xff000000, false);
        guiHandler.modules.add(title);

        infoText = new guiModuleText(1, "", guiHandler, 10, 160, 0xff000000, false);
        guiHandler.modules.add(infoText);

        researchBookSlot = new guiModuleItemHandlerSlot(5, researchBookInventory, 0, 0, 1, guiHandler, 150, 138);
        guiHandler.modules.add(researchBookSlot);
        guiModuleItemPreview researchBookIcon = new guiModuleItemPreview(guiHandler, 130, 138, new ItemStack(ITEM_RESEARCH_BOOK.get(), 1));
        guiHandler.modules.add(researchBookIcon);

        craftingProgress = new guiModuleProgressBarHorizontal6px(6, 0xffffffff, guiHandler, 10, 173);
        guiHandler.modules.add(craftingProgress);

        inventoryText = new guiModuleText(7, "Inventory", guiHandler, 10, 20, 0xff000000, false);
        guiHandler.modules.add(inventoryText);
        requirementsText = new guiModuleText(8, "Requirements", guiHandler, 100, 20, 0xff000000, false);
        guiHandler.modules.add(requirementsText);
        craftQueueText = new guiModuleText(9, "Crafting Queue", guiHandler, 10, 100, 0xff000000, false);
        guiHandler.modules.add(craftQueueText);

        openCraftingMenuButton = new guiModuleButton(10, "crafting", guiHandler, 10, 139, 60, 16, BTN_BLACK, BTN_W, BTN_H) {
            @Override
            public void onButtonClicked() {
                ItemStack book = researchBookSlot.client_getItemStackToRender();
                if (!book.isEmpty()) {
                    makeCraftingViewGui(book, null);
                    guiHandlerCraftingView.openGui(380, 250, false);
                }
            }
        };
        openCraftingMenuButton.color = 0xffffffff;
        guiHandler.modules.add(openCraftingMenuButton);

        inventorySlots = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                int targetSlot = x + y * 3;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(200 + targetSlot, inventory, targetSlot, 0, 1, guiHandler, 10 + 20 * x, 35 + 20 * y);
                guiHandler.modules.add(slot);
                inventorySlots.add(slot);
            }
        }

        requirementsInventorySlots = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                int targetSlot = x + y * 3;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(300 + targetSlot, requirementsInventory, targetSlot, -1, -1, guiHandler, 100 + 20 * x, 35 + 20 * y) {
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

        craftingQueueInventorySlots = new ArrayList<>();
        for (int x = 0; x < 8; x++) {
            int targetSlot = x;
            guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(400 + targetSlot, craftingQueueInventory, targetSlot, -1, -1, guiHandler, 10 + 20 * x, 115) {
                public void client_onMouseClick(double mx, double my, int button) {
                    ItemStack current = client_getItemStackToRender();
                    if (this.isEnabled && !current.isEmpty()) {
                        if (this.isMouseOver(mx, my, this.onGuiX, this.onGuiY, this.w, this.h)) {
                            CompoundTag info = new CompoundTag();
                            info.putString("remove_queue", CraftingRecipeManager.getIdFor(current));
                            this.guiHandler.sendToServer(info);
                        }
                    }
                }
            };
            guiHandler.modules.add(slot);
            craftingQueueInventorySlots.add(slot);
        }

        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(7, 192, 1000, 1, 0, guiHandler));
    }

    public List<ItemStack> getStackedCraftingOrders() {
        List<ItemStack> stacks = new LinkedList<>();
        for (CurrentCraftingRecipe r : currentCraftingQueue) {
            ItemStack target = CraftingRecipeManager.get(r.id).getItem();
            for (ItemStack existing : stacks) {
                if (ItemStack.isSameItemSameComponents(existing, target)) {
                    existing.grow(target.getCount());
                    target = ItemStack.EMPTY;
                }
            }
            if (!target.isEmpty()) {
                stacks.add(target);
            }
        }
        return stacks;
    }

    public List<ItemStack> getRequirementsItems() {
        List<RecipePart> parts = new ArrayList<>();
        for (CurrentCraftingRecipe c : currentCraftingQueue)
            parts.addAll(CraftingRecipeManager.get(c.id).requirements);
        return ItemUtils.toDisplayStacks(parts, level.getGameTime(), level.registryAccess());
    }

    public void updateGui(ItemStack researchBook) {
        if (!guiHandler.playersTrackingGui.isEmpty()) {

            List<ItemStack> requirements = getRequirementsItems();
            for (int i = 0; i < requirementsInventory.getSlots(); i++) {
                if (i < requirements.size()) requirementsInventory.setStackInSlot(i, requirements.get(i));
                else requirementsInventory.setStackInSlot(i, ItemStack.EMPTY);
            }

            List<ItemStack> queue = getStackedCraftingOrders();
            for (int i = 0; i < craftingQueueInventory.getSlots(); i++) {
                if (i < queue.size()) craftingQueueInventory.setStackInSlot(i, queue.get(i));
                else craftingQueueInventory.setStackInSlot(i, ItemStack.EMPTY);
            }

            if (!currentCraftingQueue.isEmpty()) {
                CurrentCraftingRecipe currentRecipe = currentCraftingQueue.getFirst();
                craftingProgress.setProgressAndSync((double) currentRecipe.progress / CraftingRecipeManager.get(currentRecipe.id).stepsRequired);
            }
            craftingProgress.setIsEnabledAndBroadcastUpdate(!currentCraftingQueue.isEmpty());

            if (customInfoTimeout > 0) infoText.setTextAndSync(customInfoString);
            else if (researchBook.isEmpty()) infoText.setTextAndSync("missing research book");
            else if (!currentCraftingQueue.isEmpty()) {
                ItemStack target = CraftingRecipeManager.get(currentCraftingQueue.getFirst().id).getItem().copyWithCount(1);
                infoText.setTextAndSync(target.getItem().getName(target).getString());
            } else infoText.setTextAndSync("idle");
        }
    }

    @Override
    public boolean hasWorkForNpc() {
        for (int i = 0; i < inventory.getSlots(); i++) {
            if (!inventory.getStackInSlot(i).isEmpty())
                return true;
        }
        return !currentCraftingQueue.isEmpty();
    }

    public void tick() {
        super.tick();
        if (!level.isClientSide) {
            guiHandler.serverTick();
            ItemStack researchBook = researchBookInventory.getStackInSlot(0);
            updateGui(researchBook);
        }
    }

    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("inventory", inventory.serializeNBT(level.registryAccess()));
        return tag;
    }

    public void readUpdateTag(CompoundTag tag) {
        if (tag.contains("inventory"))
            inventory.deserializeNBT(level.registryAccess(), tag.getCompound("inventory"));
    }

    public void sendUpdateTag(@Nullable ServerPlayer p) {
        if (p == null)
            PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
        else
            PacketDistributor.sendToPlayer(p, PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
    }

    @Override
    public void readServer(CompoundTag tag, ServerPlayer player) {
        guiHandler.readServer(tag);
        if (tag.contains("client_onLoad")) {
            sendUpdateTag(player);
        }
        if (tag.contains("request_order_amount")) {
            String id = tag.getString("request_order_amount");
            int n = 0;
            for (CurrentCraftingRecipe currentRecipe : currentCraftingQueue) {
                if (currentRecipe.id.equals(id)) {
                    n++;
                }
            }
            CompoundTag info = new CompoundTag();
            info.putInt("order_amount", n);
            PacketDistributor.sendToPlayer(player, PacketBlockEntity.getBlockEntityPacket(this, info));
        }
        if (tag.contains("add_queue")) {
            String id = tag.getString("add_queue");
            CurrentCraftingRecipe c = new CurrentCraftingRecipe(id);
            currentCraftingQueue.add(c);
            setChanged();
        }
        if (tag.contains("remove_queue")) {
            String id = tag.getString("remove_queue");
            for (int i = 0; i < currentCraftingQueue.size(); i++) {
                if (currentCraftingQueue.get(i).id.equals(id)) {
                    currentCraftingQueue.remove(i);
                    break;
                }
            }
            setChanged();
        }
    }

    @Override
    public void readClient(CompoundTag tag) {
        guiHandler.readClient(tag);
        readUpdateTag(tag);
        if (tag.contains("order_amount")) {
            int amount = tag.getInt("order_amount");
            pendingOrdersText.text = "Pending Orders: " + amount;
        }
    }

    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag currentCraftingRecipesTag = new ListTag();
        for (CurrentCraftingRecipe i : currentCraftingQueue) {
            currentCraftingRecipesTag.add(i.save(registries));
        }
        tag.put("currentCraftingRecipes", currentCraftingRecipesTag);
        tag.put("inventory", inventory.serializeNBT(registries));
    }

    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ListTag currentCraftingRecipesTag = tag.getList("currentCraftingRecipes", Tag.TAG_COMPOUND);
        currentCraftingQueue.clear();
        for (int i = 0; i < currentCraftingRecipesTag.size(); i++) {
            currentCraftingQueue.add(CurrentCraftingRecipe.load(registries, currentCraftingRecipesTag.getCompound(i)));
        }
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
    }

    public List<ItemStack> getSurplusItems(@Nullable CurrentCraftingRecipe r) {
        List<ItemStack> available = new LinkedList<>();
        List<RecipePart> reqs = new LinkedList<>();

        for (int i = 0; i < inventory.getSlots(); i++)
            available.add(inventory.getStackInSlot(i).copy());

        if (r != null) {
            for (RecipePart i : CraftingRecipeManager.get(r.id).requirements)
                reqs.add(new RecipePart(i.id, i.amount));
        }

        for (ItemStack j : available) {
            for (RecipePart i : reqs) {
                if (ARLib.utils.ItemUtils.matches(i.id, j)) {
                    int shrink = Math.min(j.getCount(), i.amount);
                    j.shrink(shrink);
                    i.amount -= shrink;
                }
            }
        }

        available.removeIf((x) -> x.isEmpty());
        return available;
    }


    public List<RecipePart> getMissingItems(@Nullable CurrentCraftingRecipe r) {
        List<ItemStack> myInputItems = new LinkedList<>();
        List<RecipePart> reqs = new LinkedList<>();

        if (r != null) {
            for (RecipePart i : CraftingRecipeManager.get(r.id).requirements)
                reqs.add(new RecipePart(i.id, i.amount));
        }

        for (int o = 0; o < inventory.getSlots(); ++o) {
            ItemStack s = inventory.getStackInSlot(o);
            if (!s.isEmpty()) {
                myInputItems.add(s.copy());
            }
        }

        for (RecipePart part : reqs) {
            for (ItemStack s : myInputItems) {
                if (ARLib.utils.ItemUtils.matches(part.id, s)) {
                    int toFill = Math.min(part.amount, s.getCount());
                    part.amount -= toFill;
                    s.shrink(toFill);
                }
            }
        }

        reqs.removeIf((x) -> x.amount == 0);
        return reqs;
    }

    public boolean hasAllRequirements(CurrentCraftingRecipe c) {
        if (c == null) return true;
        return getMissingItems(c).isEmpty();
    }

    public boolean consumeAllRequirements(CurrentCraftingRecipe r) {
        if (!hasAllRequirements(r)) return false;
        if (r != null) {
            for (RecipePart i : CraftingRecipeManager.get(r.id).requirements)
                InventoryUtils.consumeElements(List.of(), List.of(inventory), i.id, i.amount, false);
        }
        return true;
    }

    public boolean completeRecipe(CurrentCraftingRecipe r) {
        if (r == null) return false;
        if (consumeAllRequirements(r)) { // should always be true
            currentCraftingQueue.remove(r);
            CraftingRecipe recipe = CraftingRecipeManager.get(r.id);
            ItemStack target = recipe.getItem();
            for (int i = 0; i < inventory.getSlots(); i++) {
                target = inventory.insertItem(i, target, false);
            }
            if (!target.isEmpty())
                Block.popResource(level, getBlockPos().above(), target);
            return true;
        }
        return false;
    }

    public boolean hammer(Player player) {
        if (level.isClientSide) return false;
        if (currentCraftingQueue.isEmpty()) return false;

        // advance progress for the first in queue that we have all requirements for
        for (CurrentCraftingRecipe c : currentCraftingQueue) {
            CraftingRecipe recipe = CraftingRecipeManager.get(c.id);
            if (recipe == null || recipe.requiresResearcher) continue;
            if (!hasAllRequirements(c)) continue;
            c.progress++;
            player.displayClientMessage(Component.literal("Crafting: " + c.progressPercent() + "%"), true);

            if (c.progress >= recipe.stepsRequired) {
                completeRecipe(c);
            }
            return true;
        }
        return false;
    }

    public void popInventory() {
        for (int i = 0; i < inventory.getSlots(); i++) {
            Block.popResource(level, getBlockPos(), inventory.getStackInSlot(i));
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
        Block.popResource(level, getBlockPos(), researchBookInventory.getStackInSlot(0));
        researchBookInventory.setStackInSlot(0, ItemStack.EMPTY);
        setChanged();
    }

    public void openGui() {
        if (!level.isClientSide) return;
        guiHandler.openGui(176, 220, true);
    }
}
