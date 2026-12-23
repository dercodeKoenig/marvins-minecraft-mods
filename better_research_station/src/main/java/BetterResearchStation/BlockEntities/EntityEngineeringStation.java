package BetterResearchStation.BlockEntities;

import ARLib.gui.EmptyGuiHandler;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.ModularScreen;
import ARLib.gui.modules.*;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import ARLib.utils.ItemUtils;
import ARLib.utils.RecipePart;
import BetterResearchStation.Main;
import BetterResearchStation.RecipeManagement.*;
import BetterResearchStation.Items.ItemResearchBook;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

import static ARLib.gui.modules.guiModuleButton.BuiltinButtons.*;
import static BetterResearchStation.Registry.*;

public class EntityEngineeringStation extends EntityStationBase implements INetworkTagReceiver {
    public static int HAMMER_TICK_SPEED = 10;

    public List<CurrentRecipe> currentCraftingQueue;
    public ItemStackHandler requirementsInventory;
    public ItemStackHandler craftingQueueInventory;
    public ItemStackHandler inventory;

    public EmptyGuiHandler guiHandlerCraftingView;
    public GuiHandlerBlockEntity guiHandler;
    public long lastHammerTick = 0;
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

    public EntityEngineeringStation(BlockPos pos, BlockState state) {
        super(ENTITY_ENGINEERING_STATION.get(), pos, state);

        requirementsInventory = new ItemStackHandler(8) {
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return stack;
            }

            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }
        };

        inventory = new ItemStackHandler(8) {
            @Override
            public void onContentsChanged(int slot) {
                setChanged();
            }
        };

        craftingQueueInventory = new ItemStackHandler(9) {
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

    void requestOrderAmountForCraftingGui(String id) {
        CompoundTag info = new CompoundTag();
        info.putString("request_order_amount", id);
        PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityEngineeringStation.this, info));
    }

    void makeCraftingViewGui(ItemStack book, String selectedId) {
        selectedForCraftingId = selectedId;

        guiHandlerCraftingView.modules.clear();
        guiHandlerCraftingView.modules.add(new guiModuleImage(guiHandlerCraftingView, 0, 0, 380, 250, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/book_background.png"), 288, 180));

        guiModuleScrollContainer itemSlotContainer = new guiModuleScrollContainer(new LinkedList<>(), 0x20000000, guiHandlerCraftingView, 23, 28, 145, 189);
        guiHandlerCraftingView.modules.add(itemSlotContainer);

        int id = 0;

        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, false, level.registryAccess());
        List<ItemStack> allItems = new ArrayList<>(CreativeModeTabs.searchTab().getDisplayItems());
        List<String> sortedRecipeIds = new ArrayList<>(CraftingRecipeManager.all());
        sortedRecipeIds.sort(Comparator.comparingInt((recipeId) -> {
            for (int i = 0; i < allItems.size(); i++) {
                if (allItems.get(i).getItem().equals(CraftingRecipeManager.get(recipeId).getItem())) {
                    return i;
                }
            }
            return 0;
        }));

        int yBase = 5;
        int xBase = 0;
        int numXSlots = 8;
        int n = 0;
        for (String recipeId : sortedRecipeIds) {
            if (ItemResearchBook.isUnlockedForCrafting(recipeId, book)) {
                int x = xBase + n % numXSlots * 18;
                int y = yBase + n / numXSlots * 18;
                n++;
                CraftingRecipe r = CraftingRecipeManager.get(recipeId);
                guiModuleItemPreview slot1 = new guiModuleItemPreview(guiHandlerCraftingView, x, y, new ItemStack(r.getItem()));
                guiModuleImage slot2 = new guiModuleImage(guiHandlerCraftingView, x, y, 18, 18, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/slot.png"), 18, 18) {
                    public void client_onMouseClick(double mx, double my, int button) {
                        if (this.isEnabled) {
                            if (this.isMouseOver(mx, my, this.onGuiX, this.onGuiY, this.w, this.h)) {
                                makeCraftingViewGui(book, r.id);
                            }
                        }
                    }
                };
                itemSlotContainer.modules.add(slot2);
                itemSlotContainer.modules.add(slot1);
            }
        }


        guiModuleScrollContainer detailsContainer = new guiModuleScrollContainer(new LinkedList<>(), 0x20000000, guiHandlerCraftingView, 212, 28, 145, 189);
        guiHandlerCraftingView.modules.add(detailsContainer);

        if (selectedId != null) {
            CraftingRecipe selected = CraftingRecipeManager.get(selectedId);
            if (selected != null) {
                requestOrderAmountForCraftingGui(selectedId);

                int baseX = 5;
                int baseY = 30;

                //title
                detailsContainer.modules.add(new guiModuleText(id++, selected.getItem().getName(new ItemStack(selected.getItem())).getString(), guiHandlerCraftingView, baseX, baseY - 25, 0xFF000000, false));

                // requirements
                int ty = baseY;
                detailsContainer.modules.add(new guiModuleText(id++, "requirements:", guiHandlerCraftingView, baseX, ty, 0xFF000000, false));
                ty += 10;

                n = 0;
                int itemsInRow = 5;
                for (RecipePart r : selected.requirements) {
                    int x = n % itemsInRow * 20 + baseX;
                    int y = n / itemsInRow * 20 + ty;
                    detailsContainer.modules.add(new guiModuleItemPreview(guiHandlerCraftingView, x, y, ItemUtils.getItemStackFromIdOrTag(r.id, r.amount, Minecraft.getInstance().player.level().registryAccess())));
                    n++;
                }
                ty += (n / itemsInRow + 1) * 18;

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
                pendingOrdersText = new guiModuleText(id++, "", guiHandlerCraftingView, baseX, ty, 0xff000000, false);
                detailsContainer.modules.add(pendingOrdersText);
            }
        }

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

        infoText = new guiModuleText(1, "", guiHandler, 10, 140, 0xff000000, false);
        guiHandler.modules.add(infoText);

        researchBookSlot = new guiModuleItemHandlerSlot(5, researchBookInventory, 0, 0, 1, guiHandler, 170, 118);
        guiHandler.modules.add(researchBookSlot);
        guiModuleItemPreview researchBookIcon = new guiModuleItemPreview(guiHandler, 150, 118, new ItemStack(ITEM_RESEARCH_BOOK.get(), 1));
        guiHandler.modules.add(researchBookIcon);

        craftingProgress = new guiModuleProgressBarHorizontal6px(6, 0xffffffff, guiHandler, 10, 153);
        guiHandler.modules.add(craftingProgress);

        inventoryText = new guiModuleText(7, "Inventory", guiHandler, 10, 20, 0xff000000, false);
        guiHandler.modules.add(inventoryText);
        requirementsText = new guiModuleText(8, "Requirements", guiHandler, 110, 20, 0xff000000, false);
        guiHandler.modules.add(requirementsText);
        craftQueueText = new guiModuleText(9, "Crafting Queue", guiHandler, 10, 80, 0xff000000, false);
        guiHandler.modules.add(craftQueueText);

        openCraftingMenuButton = new guiModuleButton(10, "crafting", guiHandler, 10, 119, 60, 16, BTN_BLACK, BTN_W, BTN_H) {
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
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 4; x++) {
                int targetSlot = x + y * 4;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(200 + targetSlot, inventory, targetSlot, 0, 1, guiHandler, 10 + 20 * x, 35 + 20 * y);
                guiHandler.modules.add(slot);
                inventorySlots.add(slot);
            }
        }

        requirementsInventorySlots = new ArrayList<>();
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 4; x++) {
                int targetSlot = x + y * 4;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(300 + targetSlot, requirementsInventory, targetSlot, -1, -1, guiHandler, 110 + 20 * x, 35 + 20 * y);
                guiHandler.modules.add(slot);
                requirementsInventorySlots.add(slot);
            }
        }

        craftingQueueInventorySlots = new ArrayList<>();
        for (int x = 0; x < 9; x++) {
            int targetSlot = x;
            guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(400 + targetSlot, craftingQueueInventory, targetSlot, -1, -1, guiHandler, 10 + 20 * x, 95) {
                public void client_onMouseClick(double mx, double my, int button) {
                    ItemStack current = client_getItemStackToRender();
                    if (this.isEnabled && !current.isEmpty()) {
                        if (this.isMouseOver(mx, my, this.onGuiX, this.onGuiY, this.w, this.h)) {
                            CompoundTag info = new CompoundTag();
                            info.putString("remove_queue", CraftingRecipeManager.getIdFor(current.getItem()));
                            this.guiHandler.sendToServer(info);
                        }
                    }
                }
            };
            guiHandler.modules.add(slot);
            craftingQueueInventorySlots.add(slot);
        }

        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(17, 172, 300, 1, 0, guiHandler));
    }

    public List<ItemStack> getStackedCraftingOrders() {
        HashMap<Item, Integer> stacks = new HashMap<>();
        for (CurrentRecipe r : currentCraftingQueue) {
            Item target = CraftingRecipeManager.get(r.id).getItem();
            stacks.putIfAbsent(target, 0);
            stacks.put(target, stacks.get(target) + 1);
        }
        List<ItemStack> res = new ArrayList<>();
        for (Map.Entry<Item, Integer> item : stacks.entrySet()) {
            res.add(new ItemStack(item.getKey(), item.getValue()));
        }
        return res;
    }

    public List<ItemStack> getRequirementsItems() {
        List<ItemStack> reqs = new LinkedList<>();
        for (CurrentRecipe c : currentCraftingQueue) {
            for (RecipePart p : c.inputChain)
                reqs.add(ItemUtils.getItemStackFromIdOrTag(p.id, p.amount, level.registryAccess()));
        }
        List<ItemStack> fin = new LinkedList<>();
        for (ItemStack i : reqs) {
            boolean exists = false;
            for (ItemStack j : fin) {
                if (ItemStack.isSameItemSameComponents(j, i)) {
                    j.grow(i.getCount());
                    exists = true;
                }
            }
            if (!exists) fin.add(i);
        }
        return fin;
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
                CurrentRecipe currentRecipe = currentCraftingQueue.getFirst();
                int itemsMissing = 0;
                int itemsCollected = 0;
                for (RecipePart r : currentRecipe.inputChain)
                    itemsMissing += r.amount;
                for (ItemStack r : currentRecipe.collectedItems)
                    itemsCollected += r.getCount();
                int total = itemsCollected + itemsMissing;
                craftingProgress.setProgressAndSync((double) itemsCollected / total);
            }
            craftingProgress.setIsEnabledAndBroadcastUpdate(!currentCraftingQueue.isEmpty());

            if (customInfoTimeout > 0) infoText.setTextAndSync(customInfoString);
            else if (researchBook.isEmpty()) infoText.setTextAndSync("missing research book");
            else if (!currentCraftingQueue.isEmpty()) {
                ItemStack target = ItemUtils.getItemStackFromIdOrTag(CraftingRecipeManager.get(currentCraftingQueue.getFirst().id).targetItemId, 1, level.registryAccess());
                infoText.setTextAndSync(target.getItem().toString());
            } else infoText.setTextAndSync("idle");
        }
    }

    @Override
    public boolean hasWorkForNpc() {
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

    @Override
    public void readServer(CompoundTag tag, ServerPlayer player) {
        guiHandler.readServer(tag);
        if (tag.contains("request_order_amount")) {
            String id = tag.getString("request_order_amount");
            int n = 0;
            for (CurrentRecipe currentRecipe : currentCraftingQueue) {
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
            CurrentRecipe c = new CurrentRecipe(id);
            c.restartForCrafting();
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
        if (tag.contains("order_amount")) {
            int amount = tag.getInt("order_amount");
            pendingOrdersText.text = "Pending Orders: " + amount;
        }
    }

    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag currentCraftingRecipesTag = new ListTag();
        for (CurrentRecipe i : currentCraftingQueue) {
            currentCraftingRecipesTag.add(i.save(registries));
        }
        tag.put("currentCraftingRecipes", currentCraftingRecipesTag);
    }

    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ListTag currentCraftingRecipesTag = tag.getList("currentCraftingRecipes", Tag.TAG_COMPOUND);
        currentCraftingQueue.clear();
        for (int i = 0; i < currentCraftingRecipesTag.size(); i++) {
            currentCraftingQueue.add(CurrentRecipe.load(registries, currentCraftingRecipesTag.getCompound(i)));
        }
    }

    public boolean hammer(Player player) {
        if (level.isClientSide) return false;
        long now = level.getGameTime();
        if (now - lastHammerTick < HAMMER_TICK_SPEED) return false;
        lastHammerTick = now;
        if (currentCraftingQueue.isEmpty()) return false;
        CurrentRecipe c = currentCraftingQueue.getFirst();
        CraftingRecipe recipe = CraftingRecipeManager.get(c.id);
        if (recipe == null || recipe.requiresResearcher) return false;
        if (c.inputChain.isEmpty()) {
            ItemStack result = new ItemStack(recipe.getItem());
            for (int i = 0; i < inventory.getSlots() && !result.isEmpty(); i++)
                result = inventory.insertItem(i, result, false);
            if (!result.isEmpty()) Block.popResource(level, getBlockPos(), result);
            currentCraftingQueue.removeFirst();
            setChanged();
            player.displayClientMessage(Component.literal("Crafting complete!"), true);
            return true;
        }
        RecipePart required = c.inputChain.getFirst();
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && ItemUtils.matches(required.id, stack)) {
                inventory.extractItem(i, 1, false);
                required.amount--;
                if (required.amount <= 0) c.inputChain.removeFirst();
                c.addCollectedItem(stack.copyWithCount(1));
                setChanged();
                player.displayClientMessage(Component.literal("Crafting: " + c.progressPercent() + "%"), true);
                return true;
            }
        }
        player.displayClientMessage(Component.literal("Missing input item"), true);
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
        makeGui();
        guiHandler.openGui(200, 200, true);
    }
}
