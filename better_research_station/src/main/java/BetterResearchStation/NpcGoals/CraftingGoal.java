package BetterResearchStation.NpcGoals;


import ARLib.utils.ItemUtils;
import ARLib.utils.RecipePart;
import BetterResearchStation.*;
import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import BetterResearchStation.BlockEntities.EntityStationBase;
import BetterResearchStation.RecipeManagement.CraftingRecipeManager;
import BetterResearchStation.RecipeManagement.CurrentCraftingRecipe;
import BetterResearchStation.RecipeManagement.CurrentResearchRecipe;
import BetterResearchStation.Utils.NpcUtils;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedList;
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

    public EntityEngineeringStation getStation() {
        if (npc.getStation() instanceof EntityEngineeringStation station)
            return station;
        return null;
    }

    public void setAction(ResearcherNPC.Action action) {
        getCurrentRecipe().currentAction = action;
        actionTickTime = 0;
        npc.getStation().setChanged();
    }

    public CurrentCraftingRecipe getCurrentRecipe() {
        if (getStation() == null) return null;
        List<CurrentCraftingRecipe> craftingRecipes = getStation().currentCraftingQueue;
        if (craftingRecipes.isEmpty()) return null;
        return craftingRecipes.getFirst();
    }

    public void abort() {
        lastAbortTime = npc.level().getGameTime();
    }

    public boolean canUse() {
        if (npc.level().getGameTime() < lastAbortTime + abortTimeout)
            return false;

        EntityEngineeringStation station = getStation();
        if (station == null) return false;
        if (!npc.inventory.isEmpty()) return true; // unload inventory
        if (getCurrentRecipe() != null) return true; // work recipe
        if (!station.getSurplusItems(null).isEmpty()) return true; // empty station inventory
        return false;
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

        CurrentCraftingRecipe c = getCurrentRecipe();

        EntityEngineeringStation station = getStation();
        if (station == null) return;

        if (!station.getSurplusItems(c).isEmpty() || !station.hasAllRequirements(c) || !npc.inventory.isEmpty()) {
            collectMaterials(c); // sort items in & out of the station, works with c == null
            return;
        }

        if (c == null) return;

        if (c.currentAction == ResearcherNPC.Action.USE_CRAFTING_TABLE)
            useCraftingStation(c);
        else if (c.currentAction == ResearcherNPC.Action.READ_BOOK)
            readBook(c);
        else if (c.currentAction == ResearcherNPC.Action.COLLECT_MATERIALS)
            collectMaterials(c);
        else
            setAction(ResearcherNPC.Action.COLLECT_MATERIALS);
    }

    void readBook(CurrentCraftingRecipe c) {
        if (npc.moveTo(npc.getStation().getBlockPos(), 5, 0.9f)) {
            if (busyTicks == 0) {
                npc.sharedReadBookGoal.tick();
                if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 5 * 20) {
                    setAction(ResearcherNPC.Action.USE_CRAFTING_TABLE);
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

    void collectMaterials(CurrentCraftingRecipe c) {
        EntityEngineeringStation station = getStation();
        List<RecipePart> missing = station.getMissingItems(c);
        List<ItemStack> surplus = getStation().getSurplusItems(c);
        BlockPos stationStandingPos = station.getBlockPos().relative(station.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING), 1);
        npc.setItemInHand(InteractionHand.MAIN_HAND, npc.inventory);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        // if inventory has item, bring it to the station if it is required or to a nearby inventory
        if (!npc.inventory.isEmpty()) {
            if (missing.stream().anyMatch((x) -> ItemUtils.matches(x.id, npc.inventory))) {
                if (tryInsertStack(station.getBlockPos(), true, npc.inventory).getCount() != npc.inventory.getCount()) {
                    // deposit to station
                    if (npc.moveTo(stationStandingPos, 1, 0.9f)) {
                        npc.getLookControl().setLookAt(station.getBlockPos().getCenter());
                        npc.lookAt(EntityAnchorArgument.Anchor.FEET, station.getBlockPos().getCenter());
                        if (busyTicks == 0) {
                            npc.swing(InteractionHand.MAIN_HAND);
                            npc.playSound(SoundEvents.ITEM_PICKUP, 0.3F, npc.getVoicePitch());
                            npc.inventory = tryInsertStack(station.getBlockPos(), false, npc.inventory);
                            npc.setItemInHand(InteractionHand.MAIN_HAND, npc.inventory);
                            busyTicks = 7;
                        }
                    } else {
                        busyTicks = 20;
                    }
                    return;
                }
            }
            // not required or no space, insert into nearby inventory
            for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(npc.getStation().knownInventories, npc.position())) {
                if (npc.level().getBlockEntity(p) instanceof EntityStationBase)
                    continue; // not insert into research / engineering stations
                if (tryInsertStack(p, true, npc.inventory).getCount() != npc.inventory.getCount()) {
                    if (npc.moveTo(p, 3, 0.9f)) {
                        npc.getLookControl().setLookAt(p.getCenter());
                        npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
                        if (busyTicks == 0) {
                            npc.swing(InteractionHand.MAIN_HAND);
                            npc.playSound(SoundEvents.ITEM_PICKUP, 0.3F, npc.getVoicePitch());
                            npc.inventory = tryInsertStack(p, false, npc.inventory);
                            npc.setItemInHand(InteractionHand.MAIN_HAND, npc.inventory);
                            busyTicks = 7;
                        }
                    } else {
                        busyTicks = 20;
                    }
                    return;
                }
            }
            // unable to dump inventory anywhere
            abort();
            station.setCustomInfo("unable to dump inventory", 20 * 20);
            return;
        }

        if (!surplus.isEmpty()) {
            // move surplus items out of the station
            // npc inventory is empty
            if (npc.moveTo(stationStandingPos, 1, 0.9f)) {
                npc.getLookControl().setLookAt(station.getBlockPos().getCenter());
                npc.lookAt(EntityAnchorArgument.Anchor.FEET, station.getBlockPos().getCenter());
                if (busyTicks == 0) {
                    npc.swing(InteractionHand.MAIN_HAND);
                    npc.playSound(SoundEvents.ITEM_PICKUP, 0.3F, npc.getVoicePitch());
                    A:
                    {
                        for (int i = 0; i < station.inventory.getSlots(); i++) {
                            for (ItemStack toTake : surplus) {
                                if (ItemStack.isSameItemSameComponents(station.inventory.getStackInSlot(i), toTake)) {
                                    ItemStack extracted = station.inventory.extractItem(i, toTake.getCount(), false);
                                    npc.inventory = extracted;
                                    npc.setItemInHand(InteractionHand.MAIN_HAND, npc.inventory);
                                    break A;
                                }
                            }
                        }
                    }
                    npc.setItemInHand(InteractionHand.MAIN_HAND, npc.inventory);
                    busyTicks = 7;
                }
            } else {
                busyTicks = 20;
            }
            return;
        }
        if (!missing.isEmpty()) {
            // collect missing items from nearby inventories
            for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(npc.getStation().knownInventories, npc.position())) {
                if (p.equals(station.getBlockPos())) continue;
                for (RecipePart r : missing) {
                    if (!tryTakeItem(p, true, r).isEmpty()) {
                        if (npc.moveTo(p, 3, 0.9f)) {
                            npc.getLookControl().setLookAt(p.getCenter());
                            npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
                            if (busyTicks == 0) {
                                npc.swing(InteractionHand.MAIN_HAND);
                                npc.playSound(SoundEvents.ITEM_PICKUP, 0.3F, npc.getVoicePitch());
                                npc.inventory = tryTakeItem(p, false, r);
                                npc.setItemInHand(InteractionHand.MAIN_HAND, npc.inventory);
                                busyTicks = 7;
                            }
                        } else {
                            busyTicks = 20;
                        }
                        return;
                    }
                }
            }
            abort();
            station.setCustomInfo("missing input item", 20 * 20);
            return;
        }

        // all clear
        setAction(ResearcherNPC.Action.USE_CRAFTING_TABLE);
    }

    void useCraftingStation(CurrentCraftingRecipe c) {
        EntityEngineeringStation station = getStation();
        BlockPos p = station.getBlockPos().relative(station.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING), 1);

        if (npc.moveTo(p.below(), 1, 0.9f)) {
            npc.getLookControl().setLookAt(station.getBlockPos().getCenter().add(0, 0.5, 0));
            npc.lookAt(EntityAnchorArgument.Anchor.FEET, station.getBlockPos().getCenter());
            if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 5 * 20) {
                setAction(ResearcherNPC.Action.READ_BOOK);
            }
            if (Math.random() < 1.0 / 20) {
                c.progress++;
                if (c.progress >= CraftingRecipeManager.get(c.id).stepsRequired) {
                    getStation().completeRecipe(c);
                    lastAbortTime = npc.level().getGameTime() - abortTimeout + 20 * 1; // make it pause for a short time before starting next recipe
                }
            }
            if (busyTicks == 0) {
                NpcUtils.useCraftingTableAnimationTick(npc, List.of(), station.getBlockPos());
                busyTicks = npc.level().random.nextIntBetweenInclusive(5, 15);
            }
        } else {
            busyTicks = 20;
        }
    }

    public ItemStack tryTakeItem(BlockPos inventoryPos, boolean simulate, RecipePart item) {
        IItemHandler itemHandler = npc.level().getCapability(Capabilities.ItemHandler.BLOCK, inventoryPos, Direction.UP);
        if (itemHandler != null) {
            for (int i = 0; i < itemHandler.getSlots(); i++) {
                ItemStack canExtract = itemHandler.extractItem(i, item.amount, true);
                if (ItemUtils.matches(item.id, canExtract)) {
                    return itemHandler.extractItem(i, item.amount, simulate);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    public ItemStack tryInsertStack(BlockPos inventoryPos, boolean simulate, ItemStack stack) {
        IItemHandler itemHandler = npc.level().getCapability(Capabilities.ItemHandler.BLOCK, inventoryPos, Direction.UP);
        ItemStack remaining = stack;
        if (itemHandler != null) {
            for (int i = 0; i < itemHandler.getSlots(); i++) {
                remaining = itemHandler.insertItem(i, remaining, simulate);
            }
        }
        return remaining;
    }
}
