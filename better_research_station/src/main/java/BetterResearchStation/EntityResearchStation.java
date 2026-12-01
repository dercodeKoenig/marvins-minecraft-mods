package BetterResearchStation;

import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.*;
import ARLib.network.INetworkTagReceiver;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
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

import java.util.*;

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
    public CurrentResearchRecipe currentResearch;
    public List<CurrentResearchRecipe> currentCraftingRecipes;
    public String selectedEntry;
    public ItemStackHandler inputsPreviewInventory;


    public GuiHandlerBlockEntity guiHandler;
    guiModuleText infoText;
    guiModuleText lowerInfo;
    guiModuleButton hireResearcherButton;
    guiModuleItemHandlerSlot hireResearcherPaymentSlot;
    guiModuleItemStackRender hireResearcherPaymentPreview;
    guiModuleItemHandlerSlot researchBookSlot;
    guiModuleScrollContainer goalsContainer;
    List<guiModuleItemHandlerSlot> inputPreviewSlots;
    guiModuleButton researchOrCraftButton;
    guiModuleButton clearButton;
    guiModuleItemStackRender itemPreview;
    HashMap<String, guiModuleItemStackRender> goalRenders;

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
                    if (l.getBlockState(target).is(Blocks.CRAFTING_TABLE))
                        tmp_knownCraftingTables.add(target);
                }
                for (int z = -1; z <= 1; z++) {
                    BlockPos target = pos.offset(0, 0, z);
                    if (l.getBlockState(target).is(Blocks.CRAFTING_TABLE))
                        tmp_knownCraftingTables.add(target);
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
                if (allCanSeeSky)
                    tmp_knownSkyVisiblePositions.add(pos);
            }
        };

        researchBookInventory = new ItemStackHandler(1) {
            @Override
            public void onContentsChanged(int slot) {
                BlockState state = level.getBlockState(getBlockPos());
                if (state.is(RESEARCH_STATION.get())) {
                    if (getStackInSlot(0).isEmpty())
                        level.setBlock(getBlockPos(), state.setValue(ResearchStation.HAS_BOOK, false), 3);
                    else
                        level.setBlock(getBlockPos(), state.setValue(ResearchStation.HAS_BOOK, true), 3);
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

        inputsPreviewInventory = new ItemStackHandler(20) {
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return stack;
            }

            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }
        };

        currentCraftingRecipes = new LinkedList<>();

        makeGui();
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntityResearchStation) t).tick();
    }

    public void setCustomInfo(String info, int ticks) {
        customErrorString = info;
        customErrorTimeout = ticks;
    }

    public void makeGui() {
        goalRenders = new HashMap<>();
        inputPreviewSlots = new ArrayList<>();

        guiHandler = new GuiHandlerBlockEntity(this);

        guiModuleText title = new guiModuleText(-1, "Research Station", guiHandler, 5, 5, 0xff000000, false);
        guiHandler.modules.add(title);

        infoText = new guiModuleText(-5, "", guiHandler, 5, 20, 0xff000000, false);
        guiHandler.modules.add(infoText);

        lowerInfo = new guiModuleText(-6, "", guiHandler, 100, 125, 0xff000000, false);
        guiHandler.modules.add(lowerInfo);

        hireResearcherButton = new guiModuleButton(0, "hire researcher", guiHandler, 15, 35, 100, 18, BTN_BLACK, BTN_W, BTN_H);
        hireResearcherButton.color = 0xffffffff;
        guiHandler.modules.add(hireResearcherButton);

        hireResearcherPaymentSlot = new guiModuleItemHandlerSlot(1, hireResearcherPaymentInventory, 0, 0, 1, guiHandler, 120, 35);
        guiHandler.modules.add(hireResearcherPaymentSlot);

        hireResearcherPaymentPreview = new guiModuleItemStackRender(2, new ItemStack(Items.GOLD_INGOT, hireResearcherCost), 1, guiHandler, 140, 35);
        guiHandler.modules.add(hireResearcherPaymentPreview);

        researchBookSlot = new guiModuleItemHandlerSlot(323, researchBookInventory, 0, 0, 1, guiHandler, 160, 10);
        guiHandler.modules.add(researchBookSlot);
        guiModuleItemPreview researchBookIcon = new guiModuleItemPreview(guiHandler, 140, 10, new ItemStack(ITEM_RESEARCH_BOOK.get(), 1)) {
            public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                if (researchBookSlot.client_getItemStackToRender().isEmpty())
                    super.render(guiGraphics, mouseX, mouseY, partialTick); // gui space management
            }
        };
        guiHandler.modules.add(researchBookIcon);

        goalsContainer = new guiModuleScrollContainer(-9, new ArrayList<>(), 0xffd0d0d0, guiHandler, 10, 35, 50, 120);
        guiHandler.modules.add(goalsContainer);

        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 5; x++) {
                int targetSlot = x + y * 5;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(12000 + targetSlot, inputsPreviewInventory, targetSlot, -1, -1, guiHandler, 80 + 20 * x, 35 + 20 * y) {
                    public void client_onMouseClick(double mx, double my, int button) {
                        if (this.isEnabled) {
                            if (this.isMouseOver(mx, my, this.onGuiX, this.onGuiY, this.w, this.h)) {
                                CompoundTag tag = new CompoundTag();
                                tag.putInt("preview_slot_clicked", targetSlot);
                                this.guiHandler.sendToServer(tag);
                            }
                        }

                    }
                };
                guiHandler.modules.add(slot);
                inputPreviewSlots.add(slot);
            }
        }

        researchOrCraftButton = new guiModuleButton(61, "", guiHandler, 100, 120, 60, 18, BTN_BLACK, BTN_W, BTN_H);
        guiHandler.modules.add(researchOrCraftButton);

        itemPreview = new guiModuleItemStackRender(62, ItemStack.EMPTY, 1, guiHandler, 80, 120);
        guiHandler.modules.add(itemPreview);

        clearButton = new guiModuleButton(63, "X", guiHandler, 163, 120, 15, 18, BTN_BLACK, BTN_W, BTN_H);
        guiHandler.modules.add(clearButton);

        int y = 0;
        int iid = 999944;
        for (String researchId : GoalManager.all()) {
            iid++;
            guiModuleItemStackRender render = new guiModuleItemStackRender(iid, ItemStack.EMPTY, 1, guiHandler, 5, y);
            goalsContainer.modules.add(render);
            goalRenders.put(researchId, render);
            guiModuleButton selectBtn = new guiModuleButton(-1000 + y, ">", guiHandler, 30, y, 10, 18, BTN_BLACK, BTN_W, BTN_H) {
                @Override
                public void onButtonClicked() {
                    CompoundTag tag = new CompoundTag();
                    tag.putString("selectEntry", researchId);
                    this.guiHandler.sendToServer(tag);
                }
            };
            goalsContainer.modules.add(selectBtn);
            y += 20;
        }

        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(7, 160, -4000, 1, 0, guiHandler));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        floodscanBlockSearch.reset(getBlockPos(), level, blockScanRadius);
    }

    public void guiSetNoResearchBook() {
        infoText.setTextAndSync("no research book found");
        hireResearcherButton.setIsEnabledAndBroadcastUpdate(false);
        hireResearcherPaymentPreview.setIsEnabledAndBroadcastUpdate(false);
        hireResearcherPaymentSlot.setIsEnabledAndBroadcastUpdate(false);
        goalsContainer.setIsEnabledAndBroadcastUpdate(false);
        for (guiModuleItemHandlerSlot inputPreviewSlot : inputPreviewSlots) {
            inputPreviewSlot.setIsEnabledAndBroadcastUpdate(false);
        }
        researchOrCraftButton.setIsEnabledAndBroadcastUpdate(false);
        lowerInfo.setIsEnabledAndBroadcastUpdate(false);
        clearButton.setIsEnabledAndBroadcastUpdate(false);
        itemPreview.setIsEnabledAndBroadcastUpdate(false);
    }

    public void guiSetNoResearcher() {
        infoText.setTextAndSync("no researcher available");
        hireResearcherButton.setIsEnabledAndBroadcastUpdate(true);
        hireResearcherPaymentPreview.setIsEnabledAndBroadcastUpdate(true);
        hireResearcherPaymentSlot.setIsEnabledAndBroadcastUpdate(true);
        goalsContainer.setIsEnabledAndBroadcastUpdate(false);
        for (guiModuleItemHandlerSlot inputPreviewSlot : inputPreviewSlots) {
            inputPreviewSlot.setIsEnabledAndBroadcastUpdate(false);
        }
        researchOrCraftButton.setIsEnabledAndBroadcastUpdate(false);
        lowerInfo.setIsEnabledAndBroadcastUpdate(false);
        clearButton.setIsEnabledAndBroadcastUpdate(false);
        itemPreview.setIsEnabledAndBroadcastUpdate(false);
    }

    public void guiSetResearchView() {
        ItemStack researchBook = researchBookInventory.getStackInSlot(0);
        if (customErrorTimeout > 0)
            infoText.setTextAndSync(customErrorString);
        else
            infoText.setTextAndSync("Researching...");
        lowerInfo.setTextAndSync("attempt " + ResearchBook.getAttemptsCompleted(currentResearch.id, researchBook));
        hireResearcherButton.setIsEnabledAndBroadcastUpdate(false);
        hireResearcherPaymentPreview.setIsEnabledAndBroadcastUpdate(false);
        hireResearcherPaymentSlot.setIsEnabledAndBroadcastUpdate(false);
        goalsContainer.setIsEnabledAndBroadcastUpdate(true);
        for (guiModuleItemHandlerSlot inputPreviewSlot : inputPreviewSlots) {
            inputPreviewSlot.setIsEnabledAndBroadcastUpdate(true);
        }
        researchOrCraftButton.setIsEnabledAndBroadcastUpdate(false);
        lowerInfo.setIsEnabledAndBroadcastUpdate(true);
        clearButton.setIsEnabledAndBroadcastUpdate(true);
        itemPreview.setIsEnabledAndBroadcastUpdate(true);

        for (int i = 0; i < inputsPreviewInventory.getSlots(); i++) {
            inputsPreviewInventory.setStackInSlot(i, ItemStack.EMPTY);
        }
        List<ItemStack> reqs = GoalManager.get(currentResearch.id).researchRequirements;
        for (int i = 0; i < reqs.size(); i++) {
            inputsPreviewInventory.setStackInSlot(i, reqs.get(i));
        }
        itemPreview.setStackAndSync(new ItemStack(GoalManager.get(currentResearch.id).target, 1));

        for (String i : goalRenders.keySet()) {
            if (ResearchBook.hasDependenciesFilledFor(i, researchBook)) {
                goalRenders.get(i).setStackAndSync(new ItemStack(GoalManager.get(i).target, 1));
            } else {
                goalRenders.get(i).setStackAndSync(new ItemStack(Items.BARRIER, 1));
            }
        }
    }

    public void guiSetDefaultView() {
        ItemStack researchBook = researchBookInventory.getStackInSlot(0);

        hireResearcherButton.setIsEnabledAndBroadcastUpdate(false);
        hireResearcherPaymentPreview.setIsEnabledAndBroadcastUpdate(false);
        hireResearcherPaymentSlot.setIsEnabledAndBroadcastUpdate(false);
        goalsContainer.setIsEnabledAndBroadcastUpdate(true);
        for (guiModuleItemHandlerSlot inputPreviewSlot : inputPreviewSlots) {
            inputPreviewSlot.setIsEnabledAndBroadcastUpdate(true);
        }
        researchOrCraftButton.setIsEnabledAndBroadcastUpdate(selectedEntry != null);
        lowerInfo.setIsEnabledAndBroadcastUpdate(false);
        clearButton.setIsEnabledAndBroadcastUpdate(selectedEntry != null);
        itemPreview.setIsEnabledAndBroadcastUpdate(selectedEntry != null);

        for (int i = 0; i < inputsPreviewInventory.getSlots(); i++) {
            inputsPreviewInventory.setStackInSlot(i, ItemStack.EMPTY);
        }

        for (String i : goalRenders.keySet()) {
            if (ResearchBook.hasDependenciesFilledFor(i, researchBook)) {
                goalRenders.get(i).setStackAndSync(new ItemStack(GoalManager.get(i).target, 1));
            } else {
                goalRenders.get(i).setStackAndSync(new ItemStack(Items.BARRIER, 1));
            }
        }

        Goal entry = GoalManager.get(selectedEntry);
        if (entry != null) {
            itemPreview.setStackAndSync(new ItemStack(entry.target, 1));
            boolean isUnlocked = ResearchBook.isUnlocked(selectedEntry, researchBook);
            if (isUnlocked) {
                // show crafting inputs
                List<ItemStack> reqs = entry.craftingRequirements;
                for (int i = 0; i < reqs.size(); i++) {
                    inputsPreviewInventory.setStackInSlot(i, reqs.get(i));
                }
                int inQueue = 0;
                for (CurrentResearchRecipe r : currentCraftingRecipes) {
                    if (r.id.equals(selectedEntry))
                        inQueue++;
                }
                researchOrCraftButton.setTextAndSync("craft");
                infoText.setTextAndSync("In crafting queue: " + inQueue);
            } else {
                // show research inputs
                List<ItemStack> reqs = entry.researchRequirements;
                for (int i = 0; i < reqs.size(); i++) {
                    inputsPreviewInventory.setStackInSlot(i, reqs.get(i));
                }
                researchOrCraftButton.setTextAndSync("research");
                infoText.setTextAndSync("Chance of success: " + entry.successProb);
            }
        } else {
            if (customErrorTimeout > 0)
                infoText.setTextAndSync(customErrorString);
            else
                infoText.setTextAndSync("current crafting queue:");
            for (int i = 0; i < currentCraftingRecipes.size(); i++) {
                inputsPreviewInventory.setStackInSlot(i, new ItemStack(GoalManager.get(currentCraftingRecipes.get(i).id).target));
            }
        }
    }

    public void updateGui(Entity researcher, ItemStack researchBook) {
        if (!guiHandler.playersTrackingGui.isEmpty()) {
            if (researcher == null) {
                guiSetNoResearcher();
                return;
            }
            if (researchBook.isEmpty()) {
                guiSetNoResearchBook();
                return;
            }
            if (currentResearch != null) {
                guiSetResearchView();
                return;
            }
            guiSetDefaultView();
        }
    }

    public void tryCompleteReserch() {
        ItemStack book = researchBookInventory.getStackInSlot(0);
        ResearchBook.ResearchEntry entry = ResearchBook.getResearchEntry(currentResearch.id, book);
        if (entry != null) {
            entry.attempts += 1;
            if (entry.attempts > GoalManager.get(currentResearch.id).forceSuccessAfterFailedAttempts)
                entry.isComplete = true;
            else
                entry.isComplete = Math.random() < GoalManager.get(currentResearch.id).successProb;
            ResearchBook.setResearchEntry(currentResearch.id, entry, book);
            if (entry.isComplete) currentResearch = null;
            else currentResearch.restartForResearch();

            if (entry.isComplete) {
                if (level instanceof ServerLevel serverLevel) {
                    int count = 3; // 2 or 3 fireworks
                    double baseX = getBlockPos().getX() + 0.5;
                    double baseY = getBlockPos().getY() + 1.2; // just above the block
                    double baseZ = getBlockPos().getZ() + 0.5;

                    for (int i = 0; i < count; i++) {
                        ItemStack fireworkStack = new ItemStack(Items.FIREWORK_ROCKET);

                        FireworkExplosion explosion = new FireworkExplosion(
                                FireworkExplosion.Shape.SMALL_BALL,
                                IntList.of(0x00FFFF, 0xFF00FF),
                                IntList.of(0xFFFFFF),
                                false,
                                true
                        );
                        fireworkStack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));

                        double offsetX = (serverLevel.random.nextDouble() - 0.5) * 0.6;
                        double offsetZ = (serverLevel.random.nextDouble() - 0.5) * 0.6;

                        FireworkRocketEntity firework = new FireworkRocketEntity(
                                serverLevel,
                                baseX + offsetX,
                                baseY,
                                baseZ + offsetZ,
                                fireworkStack
                        );
                        serverLevel.addFreshEntity(firework);
                    }
                }
            }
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

            if (currentResearch != null) {
                selectedEntry = null;
                if (!ResearchBook.hasDependenciesFilledFor(currentResearch.id, researchBook))
                    currentResearch = null;
            }
            if (researchBook.isEmpty()) {
                currentResearch = null;
                selectedEntry = null;
            }
            if (researcher == null) {
                researcherUUID = null;
                if (level.getGameTime() % 20 == 0) {
                    // try to select existing idle researcher
                    for (ResearcherNPC i : level.getEntitiesOfClass(ResearcherNPC.class, new AABB(getBlockPos()).inflate(128))) {
                        if (i.homePosition == null) {
                            i.homePosition = getBlockPos();
                            researcherUUID = i.getUUID();
                            break;
                        }
                    }
                }
                //currentResearch = null;
                //selectedEntry = null;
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
        ItemStack researchBook = researchBookInventory.getStackInSlot(0);
        if (tag.contains("selectEntry")) {
            if (currentResearch == null) {
                String target = tag.getString("selectEntry");
                if (ResearchBook.hasDependenciesFilledFor(target, researchBook)) {
                    selectedEntry = target;
                }
            }
            setChanged();
        }
        if (tag.contains("preview_slot_clicked")) {
            int slot = tag.getInt("preview_slot_clicked");
            if (currentCraftingRecipes.size() > slot) {
                currentCraftingRecipes.remove(slot);
            }
            setChanged();
        }
        if (tag.contains("guiButtonClick")) {
            int btn = tag.getInt("guiButtonClick");
            if (btn == 0) {
                // hire researcher
                ItemStack paymentStack = hireResearcherPaymentInventory.getStackInSlot(0);
                if (paymentStack.getCount() >= hireResearcherCost) {
                    hireResearcherPaymentInventory.getStackInSlot(0).shrink(hireResearcherCost);
                    ResearcherNPC researcher = ENTITY_RESEARCHER.get().spawn((ServerLevel) level, getBlockPos().above(), MobSpawnType.COMMAND);
                    researcher.homePosition = getBlockPos();
                    researcherUUID = researcher.getUUID();
                }
            }
            if (btn == 61) {
                // research or craft button clicked
                if (currentResearch == null) {
                    if (selectedEntry != null && ResearchBook.isUnlocked(selectedEntry, researchBook)) {
                        if (currentCraftingRecipes.size() < inputsPreviewInventory.getSlots()) {
                            CurrentResearchRecipe r = new CurrentResearchRecipe(selectedEntry);
                            r.restartForCrafting();
                            currentCraftingRecipes.add(r);
                        }
                    }
                    if (selectedEntry != null && !ResearchBook.isUnlocked(selectedEntry, researchBook)) {
                        currentResearch = new CurrentResearchRecipe(selectedEntry);
                        currentResearch.restartForResearch();
                    }
                }
            }
            if (btn == 63) {
                // clear research or craft preview
                if (currentResearch != null) {
                    selectedEntry = currentResearch.id;
                    currentResearch = null;
                } else
                    selectedEntry = null;
            }
            setChanged();
        }
    }

    @Override
    public void readClient(CompoundTag tag) {
        guiHandler.readClient(tag);
    }

    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("gold_ingots", hireResearcherPaymentInventory.getStackInSlot(0).getCount());
        if (researcherUUID != null) {
            tag.putUUID("researcherUUID", researcherUUID);
        }
        tag.put("researchBookInventory", researchBookInventory.serializeNBT(registries));
        if (currentResearch != null) {
            tag.put("currentResearch", currentResearch.save(registries));
        }
        if (selectedEntry != null) {
            tag.putString("selectedEntry", selectedEntry);
        }
        ListTag currentCraftingRecipesTag = new ListTag();
        for (CurrentResearchRecipe i : currentCraftingRecipes) {
            currentCraftingRecipesTag.add(i.save(registries));
        }
        tag.put("currentCraftingRecipes", currentCraftingRecipesTag);
    }

    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        hireResearcherPaymentInventory.setStackInSlot(0, new ItemStack(Items.GOLD_INGOT, tag.getInt("gold_ingots")));
        if (tag.contains("researcherUUID"))
            researcherUUID = tag.getUUID("researcherUUID");
        researchBookInventory.deserializeNBT(registries, tag.getCompound("researchBookInventory"));
        if (tag.contains("currentResearch")) {
            currentResearch = CurrentResearchRecipe.load(registries, tag.getCompound("currentResearch"));
        }
        if (tag.contains("selectedEntry")) {
            selectedEntry = tag.getString("selectedEntry");
        }
        ListTag currentCraftingRecipesTag = tag.getList("currentCraftingRecipes", Tag.TAG_COMPOUND);
        currentCraftingRecipes.clear();
        for (int i = 0; i < currentCraftingRecipesTag.size(); i++) {
            currentCraftingRecipes.add(CurrentResearchRecipe.load(registries, currentCraftingRecipesTag.getCompound(i)));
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
        guiHandler.openGui(186, 188, true);
    }
}
