package BetterResearchStation;

import ARLib.ARLib;
import ARLib.gui.EmptyGuiHandler;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.ModularScreen;
import ARLib.gui.modules.*;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import ARLib.utils.ItemUtils;
import ARLib.utils.RecipePart;
import BetterResearchStation.RecipeManagement.*;
import com.mojang.blaze3d.platform.InputConstants;
import it.unimi.dsi.fastutil.ints.IntComparator;
import it.unimi.dsi.fastutil.ints.IntComparators;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.checkerframework.checker.units.qual.C;

import java.util.*;

///  TODO: persistent scroll container offset + search bar + large & manual station

import static ARLib.gui.modules.guiModuleButton.BuiltinButtons.*;
import static BetterResearchStation.Registry.*;

public class EntityResearchStation extends BlockEntity implements INetworkTagReceiver {

    public static final int hireResearcherCost = 2;
    public static final int blockScanRadius = 16;

    public String customErrorString = "";
    public int customErrorTimeout = 0;

    public Set<BlockPos> knownInventories;
    public Set<BlockPos> knownCraftingTables;
    public Set<BlockPos> knownSkyVisiblePositions;
    public Set<BlockPos> tmp_knownInventories;
    public Set<BlockPos> tmp_knownCraftingTables;
    public Set<BlockPos> tmp_knownSkyVisiblePositions;
    public FloodscanBlockSearch floodscanBlockSearch;

    public UUID researcherUUID;
    public ItemStackHandler hireResearcherPaymentInventory;
    public ItemStackHandler researchBookInventory;

    public CurrentRecipe currentResearch;
    public List<CurrentRecipe> currentCraftingQueue; // TODO: stack same item recipes together in gui and allow bulk crafting
    public ItemStackHandler requirementsInventory;
    public ItemStackHandler craftingQueueInventory;

    public GuiHandlerBlockEntity guiHandler; // main gui handler
    public EmptyGuiHandler guiHandlerResearchView;
    public EmptyGuiHandler guiHandlerCraftingView;

    guiModuleText infoText;
    guiModuleText craftQueueText;
    guiModuleText requirementsText;
    guiModuleProgressBarHorizontal6px researchProgress;
    guiModuleButton hireResearcherButton;
    guiModuleItemHandlerSlot hireResearcherPaymentSlot;
    guiModuleItemStackRender hireResearcherPaymentPreview;
    guiModuleItemHandlerSlot researchBookSlot;
    List<guiModuleItemHandlerSlot> requirementsInventorySlots;
    List<guiModuleItemHandlerSlot> craftingQueueInventorySlots;
    guiModuleButton openResearchMenuButton;
    guiModuleButton openCraftingMenuButton;
    guiModuleButton cancelResearchBtn;

    guiModuleText pendingOrdersText;
    String selectedForCraftingId;

    public EntityResearchStation(BlockPos pos, BlockState state) {
        super(ENTITY_RESEARCH_STATION.get(), pos, state);

        knownInventories = new HashSet<>();
        knownCraftingTables = new HashSet<>();
        knownSkyVisiblePositions = new HashSet<>();
        tmp_knownInventories = new HashSet<>();
        tmp_knownCraftingTables = new HashSet<>();
        tmp_knownSkyVisiblePositions = new HashSet<>();

        floodscanBlockSearch = new FloodscanBlockSearch() {
            public void checkTargetBlocksAround(Level l, BlockPos pos) {
                // check inventories at y and y+1
                for (int y = 0; y <= 1; y++) {
                    for (int x = -1; x <= 1; x++) {
                        BlockPos target = pos.offset(x, y, 0);
                        if (l.getCapability(Capabilities.ItemHandler.BLOCK, target, null, null, Direction.UP) instanceof IItemHandler)
                            tmp_knownInventories.add(target);
                    }
                    for (int z = -1; z <= 1; z++) {
                        BlockPos target = pos.offset(0, y, z);
                        if (l.getCapability(Capabilities.ItemHandler.BLOCK, target, null, null, Direction.UP) instanceof IItemHandler)
                            tmp_knownInventories.add(target);
                    }
                }
                // check crafting stations at y
                for (int x = -1; x <= 1; x++) {
                    BlockPos target = pos.offset(x, 0, 0);
                    if (l.getBlockState(target).is(Blocks.CRAFTING_TABLE)) tmp_knownCraftingTables.add(target);
                }
                for (int z = -1; z <= 1; z++) {
                    BlockPos target = pos.offset(0, 0, z);
                    if (l.getBlockState(target).is(Blocks.CRAFTING_TABLE)) tmp_knownCraftingTables.add(target);
                }
                // check if nearby blocks can see sky
                boolean allCanSeeSky = true;
                for (int z = -1; z <= 1; z++) {
                    for (int x = -1; x <= 1; x++) {
                        BlockPos target = pos.offset(x, 1, z);
                        if (!level.canSeeSky(target)) {
                            allCanSeeSky = false;
                        }
                    }
                }
                if (allCanSeeSky) tmp_knownSkyVisiblePositions.add(pos);
            }
        };

        researchBookInventory = new ItemStackHandler(1) {
            @Override
            public void onContentsChanged(int slot) {
                BlockState state = level.getBlockState(getBlockPos());
                if (state.is(RESEARCH_STATION.get())) {
                    if (getStackInSlot(0).isEmpty())
                        level.setBlock(getBlockPos(), state.setValue(ResearchStation.HAS_BOOK, false), 3);
                    else level.setBlock(getBlockPos(), state.setValue(ResearchStation.HAS_BOOK, true), 3);
                }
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

        hireResearcherPaymentInventory = new ItemStackHandler(1) {
            @Override
            public void onContentsChanged(int slot) {
                setChanged();
            }

            @Override
            protected int getStackLimit(int slot, ItemStack stack) {
                return hireResearcherCost;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                if (researcherUUID != null) return false;
                return stack.getItem().equals(Items.GOLD_INGOT);
            }
        };

        requirementsInventory = new ItemStackHandler(16) {
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return stack;
            }

            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }
        };

        craftingQueueInventory = new ItemStackHandler(16) {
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
        ((EntityResearchStation) t).tick();
    }

    public void setCustomInfo(String info, int ticks) {
        customErrorString = info;
        customErrorTimeout = ticks;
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
            if (!ResearchBook.isResearchComplete(researchId, book)) {
                if (ResearchBook.hasDependenciesFilledForResearch(researchId, book)) {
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
            if (!ResearchBook.isResearchComplete(researchId, book)) {
                if (!ResearchBook.hasDependenciesFilledForResearch(researchId, book) && ResearchBook.hasDependenciesFilledForViewing(researchId, book)) {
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
                detailsContainer.modules.add(new guiModuleText(id++, selected.name, guiHandler, baseX, baseY - 25, 0xFF000000, false));

                //unlocked items
                detailsContainer.modules.add(new guiModuleText(id++, "Unlocked Items:", guiHandler, baseX, baseY - 15, 0xFF000000, false));

                int itemsInRow = 5;
                int n = 0;
                for (String craftingId : CraftingRecipeManager.all()) {
                    CraftingRecipe r = CraftingRecipeManager.get(craftingId);
                    int x = n % itemsInRow * 20 + baseX;
                    int y = n / itemsInRow * 20 + baseY;
                    if (r.dependency != null && r.dependency.equals(selectedId)) {
                        detailsContainer.modules.add(new guiModuleItemPreview(guiHandler, x, y, new ItemStack(r.getItem())));
                        n++;
                    }
                }

                // requirements
                int ty = 30 + n / itemsInRow * 18 + baseY;
                detailsContainer.modules.add(new guiModuleText(id++, "requirements:", guiHandler, baseX, ty, 0xFF000000, false));
                ty += 10;

                n = 0;
                for (RecipePart r : selected.requirements) {
                    int x = n % itemsInRow * 20 + baseX;
                    int y = n / itemsInRow * 20 + ty;
                    detailsContainer.modules.add(new guiModuleItemPreview(guiHandler, x, y, ItemUtils.getItemStackFromIdOrTag(r.id, r.amount, Minecraft.getInstance().player.level().registryAccess())));
                    n++;
                }
                ty += (n / itemsInRow + 1) * 18;

                for (String r : selected.dependencies) {
                    if (!ResearchBook.isResearchComplete(r, book)) {
                        detailsContainer.modules.add(new guiModuleText(id++, ResearchRecipeManager.get(r).name, guiHandler, baseX, ty + 3, 0xFF000000, false));
                        guiModuleButton btn1 = new guiModuleButton(id++, "?", guiHandler, baseX + 120, ty, 12, 12, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/btn.png"), 10, 10) {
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
                if (ResearchBook.hasDependenciesFilledForResearch(selectedId, book)) {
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

    void requestOrderAmountForCraftingGui(String id) {
        CompoundTag info = new CompoundTag();
        info.putString("request_order_amount", id);
        PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityResearchStation.this, info));
    }

    void makeCraftingViewGui(ItemStack book, String selectedId) {
        selectedForCraftingId = selectedId;

        guiHandlerCraftingView.modules.clear();
        guiHandlerCraftingView.modules.add(new guiModuleImage(guiHandlerCraftingView, 0, 0, 380, 250, ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/book_background.png"), 288, 180));

        guiModuleScrollContainer itemSlotContainer = new guiModuleScrollContainer(new LinkedList<>(), 0x20000000, guiHandlerResearchView, 23, 28, 145, 189);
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
            if (ResearchBook.isUnlockedForCrafting(recipeId, book)) {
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


        guiModuleScrollContainer detailsContainer = new guiModuleScrollContainer(new LinkedList<>(), 0x20000000, guiHandlerResearchView, 212, 28, 145, 189);
        guiHandlerCraftingView.modules.add(detailsContainer);

        if (selectedId != null) {
            CraftingRecipe selected = CraftingRecipeManager.get(selectedId);
            if (selected != null) {
                requestOrderAmountForCraftingGui(selectedId);

                int baseX = 5;
                int baseY = 30;

                //title
                detailsContainer.modules.add(new guiModuleText(id++, selected.getItem().getName(new ItemStack(selected.getItem())).getString(), guiHandler, baseX, baseY - 25, 0xFF000000, false));

                // requirements
                int ty = baseY;
                detailsContainer.modules.add(new guiModuleText(id++, "requirements:", guiHandler, baseX, ty, 0xFF000000, false));
                ty += 10;

                n = 0;
                int itemsInRow = 5;
                for (RecipePart r : selected.requirements) {
                    int x = n % itemsInRow * 20 + baseX;
                    int y = n / itemsInRow * 20 + ty;
                    detailsContainer.modules.add(new guiModuleItemPreview(guiHandler, x, y, ItemUtils.getItemStackFromIdOrTag(r.id, r.amount, Minecraft.getInstance().player.level().registryAccess())));
                    n++;
                }
                ty += (n / itemsInRow + 1) * 18;

                ty += 10;
                guiModuleButton craftBtn = new guiModuleButton(id++, "+", guiHandlerResearchView, baseX, ty, 50, 16, BTN_BLACK, BTN_W, BTN_H) {
                    @Override
                    public void onButtonClicked() {
                        CompoundTag info = new CompoundTag();
                        info.putString("add_queue", selectedId);
                        PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityResearchStation.this, info));
                        requestOrderAmountForCraftingGui(selectedId);
                    }
                };
                detailsContainer.modules.add(craftBtn);
                guiModuleButton removeCraftBtn = new guiModuleButton(id++, "-", guiHandlerResearchView, baseX + 60, ty, 50, 16, BTN_BLACK, BTN_W, BTN_H) {
                    @Override
                    public void onButtonClicked() {
                        CompoundTag info = new CompoundTag();
                        info.putString("remove_queue", selectedId);
                        PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(EntityResearchStation.this, info));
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
                EntityResearchStation.this.openGui();
            }
        };
        guiHandlerResearchView = new EmptyGuiHandler() {
            public void onGuiClose() {
                EntityResearchStation.this.openGui();
            }
        };

        guiModuleText title = new guiModuleText(0, "Research Station", guiHandler, 5, 5, 0xff000000, false);
        guiHandler.modules.add(title);

        infoText = new guiModuleText(1, "", guiHandler, 10, 140, 0xff000000, false);
        guiHandler.modules.add(infoText);

        hireResearcherButton = new guiModuleButton(2, "hire researcher", guiHandler, 15, 30, 100, 18, BTN_BLACK, BTN_W, BTN_H);
        hireResearcherButton.color = 0xffffffff;
        guiHandler.modules.add(hireResearcherButton);

        hireResearcherPaymentSlot = new guiModuleItemHandlerSlot(3, hireResearcherPaymentInventory, 0, 0, 1, guiHandler, 120, 30);
        guiHandler.modules.add(hireResearcherPaymentSlot);

        hireResearcherPaymentPreview = new guiModuleItemStackRender(4, new ItemStack(Items.GOLD_INGOT, hireResearcherCost), 1, guiHandler, 140, 30);
        guiHandler.modules.add(hireResearcherPaymentPreview);

        researchBookSlot = new guiModuleItemHandlerSlot(5, researchBookInventory, 0, 0, 1, guiHandler, 170, 118);
        guiHandler.modules.add(researchBookSlot);
        guiModuleItemPreview researchBookIcon = new guiModuleItemPreview(guiHandler, 150, 118, new ItemStack(ITEM_RESEARCH_BOOK.get(), 1));
        guiHandler.modules.add(researchBookIcon);

        researchProgress = new guiModuleProgressBarHorizontal6px(6, 0xffffffff, guiHandler, 10, 153);
        guiHandler.modules.add(researchProgress);

        craftQueueText = new guiModuleText(7, "Crafting Orders", guiHandler, 10, 20, 0xff000000, false);
        guiHandler.modules.add(craftQueueText);
        requirementsText = new guiModuleText(8, "Requirements", guiHandler, 110, 20, 0xff000000, false);
        guiHandler.modules.add(requirementsText);

        openCraftingMenuButton = new guiModuleButton(9, "crafting", guiHandler, 80, 119, 60, 16, BTN_BLACK, BTN_W, BTN_H) {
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

        cancelResearchBtn = new guiModuleButton(11, "x", guiHandler, 171, 138, 16, 16, BTN_BLACK, BTN_W, BTN_H);
        cancelResearchBtn.color = 0xffffffff;
        guiHandler.modules.add(cancelResearchBtn);

        craftingQueueInventorySlots = new ArrayList<>();
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                int targetSlot = x + y * 4;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(100 + targetSlot, craftingQueueInventory, targetSlot, -1, -1, guiHandler, 10 + 20 * x, 35 + 20 * y) {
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
        }

        requirementsInventorySlots = new ArrayList<>();
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                int targetSlot = x + y * 4;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(200 + targetSlot, requirementsInventory, targetSlot, -1, -1, guiHandler, 110 + 20 * x, 35 + 20 * y) {
                };
                guiHandler.modules.add(slot);
                requirementsInventorySlots.add(slot);
            }
        }

        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(17, 172, 300, 1, 0, guiHandler));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        floodscanBlockSearch.reset(getBlockPos(), level, blockScanRadius);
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
        if (currentResearch != null) {
            for (RecipePart p : currentResearch.inputChain)
                reqs.add(ItemUtils.getItemStackFromIdOrTag(p.id, p.amount, level.registryAccess()));
        }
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

    public void updateGui(Entity researcher, ItemStack researchBook) {
        if (!guiHandler.playersTrackingGui.isEmpty()) {

            hireResearcherButton.setIsEnabledAndBroadcastUpdate(researcher == null);
            hireResearcherPaymentPreview.setIsEnabledAndBroadcastUpdate(researcher == null);
            hireResearcherPaymentSlot.setIsEnabledAndBroadcastUpdate(researcher == null);

            List<ItemStack> requirements = getRequirementsItems();
            for (int i = 0; i < requirementsInventory.getSlots(); i++) {
                if (i < requirements.size()) requirementsInventory.setStackInSlot(i, requirements.get(i));
                else requirementsInventory.setStackInSlot(i, ItemStack.EMPTY);
                requirementsInventorySlots.get(i).setIsEnabledAndBroadcastUpdate(researcher != null);
            }

            List<ItemStack> queue = getStackedCraftingOrders();
            for (int i = 0; i < craftingQueueInventory.getSlots(); i++) {
                if (i < queue.size()) craftingQueueInventory.setStackInSlot(i, queue.get(i));
                else craftingQueueInventory.setStackInSlot(i, ItemStack.EMPTY);
                craftingQueueInventorySlots.get(i).setIsEnabledAndBroadcastUpdate(researcher != null);
            }
            craftQueueText.setIsEnabledAndBroadcastUpdate(researcher != null);
            requirementsText.setIsEnabledAndBroadcastUpdate(researcher != null);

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

            if (customErrorTimeout > 0) infoText.setTextAndSync(customErrorString);
            else if (researchBook.isEmpty()) infoText.setTextAndSync("missing research book");
            else if (researcher == null) infoText.setTextAndSync("no researcher available");
            else if (currentResearch != null)
                infoText.setTextAndSync("Research: " + ResearchRecipeManager.get(currentResearch.id).name);
            else if (!currentCraftingQueue.isEmpty())
                infoText.setTextAndSync(currentCraftingQueue.size() + " items requested");
            else infoText.setTextAndSync("idle");
        }
    }

    public void CompleteReserch() {
        ItemStack book = researchBookInventory.getStackInSlot(0);
        ResearchBook.setResearchComplete(currentResearch.id, book);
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

    public void tick() {
        if (!level.isClientSide) {
            guiHandler.serverTick();
            ServerLevel serverLevel = (ServerLevel) level;
            Entity researcher = serverLevel.getEntity(researcherUUID);
            ItemStack researchBook = researchBookInventory.getStackInSlot(0);
            updateGui(researcher, researchBook);

            if (customErrorTimeout > 0) customErrorTimeout--;

            if (currentResearch != null && !ResearchBook.hasDependenciesFilledForResearch(currentResearch.id, researchBook)) {
                currentResearch = null;
            }
            if (currentResearch != null && ResearchBook.isResearchComplete(currentResearch.id, researchBook)) {
                currentResearch = null;
            }
            if (researchBook.isEmpty()) {
                currentResearch = null;
            }
            if (researcher == null) {
                researcherUUID = null;
                if (level.getGameTime() % 20 == 0) {
                    // try to select existing idle researcher
                    List<ResearcherNPC> npcs = level.getEntitiesOfClass(ResearcherNPC.class, new AABB(getBlockPos()).inflate(128));
                    npcs.sort((npc1, npc2) -> (int) (npc1.position().distanceTo(getBlockPos().getCenter()) - npc2.position().distanceTo(getBlockPos().getCenter())));
                    for (ResearcherNPC i : npcs) {
                        if (i.homePosition == null) {
                            i.homePosition = getBlockPos();
                            researcherUUID = i.getUUID();
                            break;
                        }
                    }
                }
            }

            if (Math.random() < 0.002 && !floodscanBlockSearch.hasWork()) {
                tmp_knownCraftingTables.clear();
                tmp_knownInventories.clear();
                tmp_knownSkyVisiblePositions.clear();
                floodscanBlockSearch.reset(getBlockPos(), level, blockScanRadius);
            }
            if (floodscanBlockSearch.hasWork()) {
                floodscanBlockSearch.tick();
                if (!floodscanBlockSearch.hasWork()) {
                    knownInventories.clear();
                    knownInventories.addAll(tmp_knownInventories);
                    knownCraftingTables.clear();
                    knownCraftingTables.addAll(tmp_knownCraftingTables);
                    knownSkyVisiblePositions.clear();
                    knownSkyVisiblePositions.addAll(tmp_knownSkyVisiblePositions);
                }
            }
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
        if (tag.contains("start_research")) {
            String id = tag.getString("start_research");
            currentResearch = new CurrentRecipe(id);
            currentResearch.restartForResearch();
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
        if (tag.contains("guiButtonClick")) {
            int btn = tag.getInt("guiButtonClick");
            if (btn == 2) {
                // hire researcher
                ItemStack paymentStack = hireResearcherPaymentInventory.getStackInSlot(0);
                if (paymentStack.getCount() >= hireResearcherCost) {
                    hireResearcherPaymentInventory.getStackInSlot(0).shrink(hireResearcherCost);
                    ResearcherNPC researcher = ENTITY_RESEARCHER.get().spawn((ServerLevel) level, getBlockPos().above(), MobSpawnType.COMMAND);
                    researcher.homePosition = getBlockPos();
                    researcherUUID = researcher.getUUID();
                }
            }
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
        if (tag.contains("order_amount")) {
            int amount = tag.getInt("order_amount");
            pendingOrdersText.text = "Pending Orders: " + amount;
        }
    }

    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("hireResearcherPaymentInventory", hireResearcherPaymentInventory.serializeNBT(registries));
        if (researcherUUID != null) {
            tag.putUUID("researcherUUID", researcherUUID);
        }
        tag.put("researchBookInventory", researchBookInventory.serializeNBT(registries));
        if (currentResearch != null) {
            tag.put("currentResearch", currentResearch.save(registries));
        }
        ListTag currentCraftingRecipesTag = new ListTag();
        for (CurrentRecipe i : currentCraftingQueue) {
            currentCraftingRecipesTag.add(i.save(registries));
        }
        tag.put("currentCraftingRecipes", currentCraftingRecipesTag);
    }

    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        hireResearcherPaymentInventory.deserializeNBT(registries, tag.getCompound("hireResearcherPaymentInventory"));
        if (tag.contains("researcherUUID")) researcherUUID = tag.getUUID("researcherUUID");
        researchBookInventory.deserializeNBT(registries, tag.getCompound("researchBookInventory"));
        if (tag.contains("currentResearch")) {
            currentResearch = CurrentRecipe.load(registries, tag.getCompound("currentResearch"));
        }
        ListTag currentCraftingRecipesTag = tag.getList("currentCraftingRecipes", Tag.TAG_COMPOUND);
        currentCraftingQueue.clear();
        for (int i = 0; i < currentCraftingRecipesTag.size(); i++) {
            currentCraftingQueue.add(CurrentRecipe.load(registries, currentCraftingRecipesTag.getCompound(i)));
        }
    }

    public void popInventory() {
        Block.popResource(level, getBlockPos(), hireResearcherPaymentInventory.getStackInSlot(0));
        hireResearcherPaymentInventory.setStackInSlot(0, ItemStack.EMPTY);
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
