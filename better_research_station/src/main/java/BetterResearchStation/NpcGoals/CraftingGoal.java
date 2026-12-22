package BetterResearchStation.NpcGoals;


import ARLib.utils.ItemUtils;
import ARLib.utils.RecipePart;
import BetterResearchStation.*;
import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import BetterResearchStation.BlockEntities.EntityResearchStation;
import BetterResearchStation.BlockEntities.EntityStationBase;
import BetterResearchStation.RecipeManagement.CraftingRecipeManager;
import BetterResearchStation.RecipeManagement.CurrentRecipe;
import BetterResearchStation.Utils.NpcUtils;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.EnumSet;
import java.util.List;

public class CraftingGoal extends Goal {

    public ResearcherNPC npc;
    int busyTicks;
    long lastAbortTime = 0;
    int abortTimeout = 20 * 20;
    int actionTickTime = 0;

    public CraftingGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public EntityEngineeringStation getStation(){
        if(npc.getStation() instanceof EntityEngineeringStation station)
            return station;
        return null;
    }

    public void setAction(ResearcherNPC.Action action) {
        getCurrentRecipe().currentAction = action;
        actionTickTime = 0;
        npc.getStation().setChanged();
    }

    public CurrentRecipe getCurrentRecipe() {
        if (getStation() == null) return null;
        List<CurrentRecipe> craftingRecipes = getStation().currentCraftingQueue;
        if (craftingRecipes.isEmpty()) return null;
        return craftingRecipes.getFirst();
    }

    public void setFinishedCurrentRecipe() {
        // remove recipe from stations crafting queue
        if (getStation() == null) return;
        List<CurrentRecipe> craftingRecipes = getStation().currentCraftingQueue;
        if (craftingRecipes.isEmpty()) return;
        craftingRecipes.removeFirst();
        lastAbortTime = npc.level().getGameTime() - abortTimeout + 20 * 2; // make it pause for a short time before starting next recipe
    }

    public void abort() {
        lastAbortTime = npc.level().getGameTime();
    }

    public boolean canUse() {
        return getCurrentRecipe() != null && npc.level().getGameTime() > lastAbortTime + abortTimeout;
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    public void start() {
    }

    public void stop() {
        npc.stopUsingItem();
        npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        npc.getEntityData().set(ResearcherNPC.READING_BOOK, false);
        npc.getEntityData().set(ResearcherNPC.SITTING, false);
    }

    public void tick() {
        if (busyTicks > 0) busyTicks--;
        actionTickTime++;

        CurrentRecipe c = getCurrentRecipe();
        if (c == null) return;

        if (c.currentAction == ResearcherNPC.Action.COLLECT_MATERIALS)
            collectMaterials(c);
        else if (c.currentAction == ResearcherNPC.Action.USE_CRAFTING_TABLE)
            useCraftingTable(c);
        else if (c.currentAction == ResearcherNPC.Action.FINALIZE)
            finalize(c);
        else if (c.currentAction == ResearcherNPC.Action.READ_BOOK)
            readBook(c);
        else
            setAction(ResearcherNPC.Action.READ_BOOK);
    }

    void readBook(CurrentRecipe c) {
        if (npc.moveTo(npc.getStation().getBlockPos(), 5, 0.9f)) {
            if (busyTicks == 0) {
                npc.sharedReadBookGoal.tick();
                if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 5 * 20) {
                    if (!getCurrentRecipe().inputChain.isEmpty()) {
                        setAction(ResearcherNPC.Action.COLLECT_MATERIALS);
                    } else {
                        setAction(ResearcherNPC.Action.USE_CRAFTING_TABLE);
                    }
                    npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    npc.getEntityData().set(ResearcherNPC.SITTING, false);
                    npc.getEntityData().set(ResearcherNPC.READING_BOOK, false);
                    return;
                }
            }
        } else {
            busyTicks = 20;
        }
    }

    void collectMaterials(CurrentRecipe c) {
        if (c.inputChain.isEmpty()) {
            setAction(ResearcherNPC.Action.USE_CRAFTING_TABLE);
            return;
        }
        RecipePart required = c.inputChain.getFirst();
        if (required.amount <= 0) {
            c.inputChain.removeFirst();
            return;
        }
        for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(npc.getStation().knownInventories, npc.position())) {
            IItemHandler itemhandler = npc.level().getCapability(Capabilities.ItemHandler.BLOCK, p, Direction.UP);
            if (itemhandler != null) {
                for (int i = 0; i < itemhandler.getSlots(); i++) {
                    ItemStack canExtract = itemhandler.extractItem(i, 1, true);
                    if (ItemUtils.matches(required.id, canExtract) && ItemStack.isSameItemSameComponents(canExtract, new ItemStack(canExtract.getItem()))) {
                        if (npc.moveTo(p.below(), 3, 0.9f)) {
                            npc.getLookControl().setLookAt(p.getCenter());
                            npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
                            if (busyTicks == 0) {
                                ItemStack extracted = itemhandler.extractItem(i, 1, false);
                                npc.swing(InteractionHand.MAIN_HAND);
                                npc.setItemInHand(InteractionHand.MAIN_HAND, extracted.copy());
                                npc.playSound(SoundEvents.ITEM_PICKUP, 0.3F, npc.getVoicePitch());
                                c.inputChain.getFirst().amount--;
                                c.addCollectedItem(extracted);
                                npc.getStation().setChanged();
                                busyTicks = 7;
                            }
                        } else {
                            npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                            npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                            busyTicks = 20;
                        }
                        return;
                    }
                }
            }
        }
        abort();
        npc.getStation().setCustomInfo("Missing " + required.id, 30 * 20);
    }

    void useCraftingTable(CurrentRecipe c) {
        EntityEngineeringStation station = getStation();
        if (station.knownCraftingTables.isEmpty()) {
            abort();
            station.setCustomInfo("Missing Crafting Table", 30 * 20);
            return;
        }
        BlockPos p = NpcUtils.sortBlockPosByDistanceToVec(station.knownCraftingTables, npc.position()).getFirst();
        List<String> excludes = CraftingRecipeManager.get(c.id).excludeFromCraftingAnimation;
        List<ItemStack> craftingInputs = c.collectedItems.stream().filter(i -> excludes.stream().noneMatch(s -> ItemUtils.matches(s, i))).toList();

        if (npc.moveTo(p.below(), 3, 0.9f)) {
            npc.getLookControl().setLookAt(p.getCenter().add(0, 0.5, 0));
            npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
            if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 5 * 20) {
                if (Math.random() < CraftingRecipeManager.get(c.id).speedFactor)
                    setAction(ResearcherNPC.Action.FINALIZE);
                else
                    setAction(ResearcherNPC.Action.READ_BOOK);
                return;
            }
            if (busyTicks == 0) {
                NpcUtils.useCraftingTableAnimationTick(npc, craftingInputs, p);
                busyTicks = npc.level().random.nextIntBetweenInclusive(5, 15);
            }
        } else {
            ItemStack mainHand = npc.getItemInHand(InteractionHand.MAIN_HAND);
            ItemStack offHand = npc.getItemInHand(InteractionHand.OFF_HAND);
            boolean mainHandValid = false;
            boolean offHandValid = false;
            for (ItemStack s : craftingInputs) {
                if (ItemStack.isSameItemSameComponents(s, mainHand))
                    mainHandValid = true;
                if (ItemStack.isSameItemSameComponents(s, offHand))
                    offHandValid = true;
            }
            if (!mainHandValid)
                npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (!offHandValid)
                npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            busyTicks = 20;
        }
    }

    void finalize(CurrentRecipe c) {
        if (!c.inputChain.isEmpty()) {
            setAction(ResearcherNPC.Action.READ_BOOK);
            return;
        }

        ItemStack output = new ItemStack(CraftingRecipeManager.get(getCurrentRecipe().id).getItem());
        BlockPos outputInventoryPos = getNearestInventoryWithSpaceFor(output);
        if (outputInventoryPos == null) {
            abort();
            npc.getStation().setCustomInfo("No inventory space", 30 * 20);
            return;
        }
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        npc.setItemInHand(InteractionHand.MAIN_HAND, output);

        if (npc.moveTo(outputInventoryPos.below(), 3, 0.9f)) {
            npc.getLookControl().setLookAt(outputInventoryPos.getCenter().add(0, 0.5, 0));
            npc.lookAt(EntityAnchorArgument.Anchor.FEET, outputInventoryPos.getCenter());
            if (busyTicks == 0) {
                npc.swing(InteractionHand.MAIN_HAND);
                npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                setFinishedCurrentRecipe();
                boolean res = tryInsertOutput(outputInventoryPos, false, output);
                if (!res)
                    throw new RuntimeException("unable to insert output item into output inventory");
            }
        } else {
            busyTicks = 30;
        }
    }

    public boolean tryInsertOutput(BlockPos inventoryPos, boolean simulate, ItemStack output) {
        IItemHandler itemHandler = npc.level().getCapability(Capabilities.ItemHandler.BLOCK, inventoryPos, Direction.UP);
        if (itemHandler != null) {
            for (int i = 0; i < itemHandler.getSlots(); i++) {
                if (itemHandler.insertItem(i, output, simulate).isEmpty())
                    return true;
            }
        }
        return false;
    }

    public BlockPos getNearestInventoryWithSpaceFor(ItemStack stack) {
        EntityStationBase station = getStation();
        if (station == null) return null;
        for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(station.knownInventories, station.getBlockPos().getCenter())) {
            if (tryInsertOutput(p, true, stack)) {
                return p;
            }
        }
        return null;
    }
}
