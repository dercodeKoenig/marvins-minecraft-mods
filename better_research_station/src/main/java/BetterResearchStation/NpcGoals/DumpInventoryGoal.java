package BetterResearchStation.NpcGoals;


import ARLib.utils.ItemUtils;
import ARLib.utils.RecipePart;
import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import BetterResearchStation.BlockEntities.EntityStationBase;
import BetterResearchStation.RecipeManagement.CraftingRecipeManager;
import BetterResearchStation.RecipeManagement.CurrentCraftingRecipe;
import BetterResearchStation.ResearcherNPC;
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

import java.util.EnumSet;
import java.util.List;

public class DumpInventoryGoal extends Goal {

    public ResearcherNPC npc;
    int busyTicks;
    long lastAbortTime = 0;
    int abortTimeout = 20 * 20;

    public DumpInventoryGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }


    public void abort() {
        lastAbortTime = npc.level().getGameTime();
    }

    public boolean canUse() {
        if (npc.level().getGameTime() < lastAbortTime + abortTimeout)
            return false;
        npc.setItemInHand(InteractionHand.MAIN_HAND, npc.inventory); // so it should still hold the item in hand when unable to dump
        if (npc.getStation() == null) return false;
        return !npc.inventory.isEmpty();
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    public void start() {
    }

    public void stop() {
        npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    }

    public void tick() {
        EntityStationBase station = npc.getStation();
        if (station == null) return;
        if (busyTicks > 0) busyTicks--;
        npc.setItemInHand(InteractionHand.MAIN_HAND, npc.inventory);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(station.knownInventories, npc.position())) {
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
        npc.getStation().setCustomInfo("unable to dump inventory", 20 * 20);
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
