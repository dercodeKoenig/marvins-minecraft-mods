package BetterResearchStation.NpcGoals;


import BetterResearchStation.*;
import BetterResearchStation.BlockEntities.EntityResearchStation;
import BetterResearchStation.BlockEntities.EntityStationBase;
import BetterResearchStation.Utils.NpcUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.*;

public class EatGoal extends Goal {

    public ResearcherNPC npc;
    int busyTicks;
    long lastAbortTime = 0;
    int abortTimeout = 20 * 20;

    public EatGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public void abort() {
        lastAbortTime = npc.level().getGameTime();
    }

    public boolean canUse() {
        if (Math.random() > 0.01)
            return false;
        if (npc.level().getGameTime() < lastAbortTime + abortTimeout)
            return false;
        if (npc.getStation() == null)
            return false;
        if (npc.hunger > 10)
            return false;
        boolean hasFoodNearby = getNearestInventoryWithFood() != null;
        if (!hasFoodNearby) {
            abort(); // avoid frequent rescan
            return false;
        }
        return true;
    }

    public boolean canContinueToUse() {
        return npc.level().getGameTime() > lastAbortTime + abortTimeout && npc.hunger < 15;
    }

    public ItemStack tryTakeFood(BlockPos inventoryPos, boolean simulate) {
        IItemHandler itemHandler = npc.level().getCapability(Capabilities.ItemHandler.BLOCK, inventoryPos, Direction.UP);
        if (itemHandler != null) {
            for (int i = 0; i < itemHandler.getSlots(); i++) {
                ItemStack canExtract = itemHandler.extractItem(i, 1, simulate);
                if (canExtract.has(DataComponents.FOOD)) {
                    return canExtract;
                }
            }
        }
        return null;
    }

    public BlockPos getNearestInventoryWithFood() {
        EntityStationBase station = npc.getStation();
        if (station == null) return null;
        for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(station.knownInventories, npc.position())) {
            if (tryTakeFood(p, true) != null) {
                return p;
            }
        }
        return null;
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    public void start() {
        npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    }

    public void stop() {
        npc.stopUsingItem();
        npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    }

    public void tick() {
        if (busyTicks > 0) busyTicks--;

        BlockPos foodPos = getNearestInventoryWithFood();
        if (foodPos == null) {
            abort();
            return;
        }
        if (npc.isUsingItem()) {
            busyTicks = 20;
            return;
        }
        if (npc.moveTo(foodPos.below(), 3, 0.9f)) {
            if (busyTicks == 0 && npc.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
                ItemStack extracted = tryTakeFood(foodPos, false);
                npc.swing(InteractionHand.MAIN_HAND);
                npc.setItemInHand(InteractionHand.MAIN_HAND, extracted);
                busyTicks = 20;
            } else if (busyTicks == 0 && npc.getItemInHand(InteractionHand.MAIN_HAND).has(DataComponents.FOOD)) {
                npc.startUsingItem(InteractionHand.MAIN_HAND);
            }
        } else {
            npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            busyTicks = 20;
        }
    }
}
