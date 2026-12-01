package BetterResearchStation.NpcGoals;


import BetterResearchStation.EntityResearchStation;
import BetterResearchStation.NpcUtils;
import BetterResearchStation.ResearcherNPC;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Set;

import static BetterResearchStation.Registry.ITEM_OPEN_RESEARCH_BOOK_1;

public class UseSpyglassGoal extends Goal {

    public ResearcherNPC npc;
    public int busyTicks;
    public int useDuration;
    public Vec3 lookVec;

    public UseSpyglassGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean canUse() {
        return (Math.random() < 0.002 && npc.getStation() != null);
    }

    public boolean canContinueToUse() {
        return useDuration <= 0;
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    public void start() {
        npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        useDuration = npc.level().random.nextIntBetweenInclusive(20 * 10, 20 * 30);
        lookVec = null;
    }

    public void stop() {
        npc.stopUsingItem();
        npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    }

    public void tick() {
        if (busyTicks > 0) busyTicks--;
        useDuration--;

        if (lookVec != null) {
            npc.getLookControl().setLookAt(lookVec);
            if(!npc.isUsingItem() && npc.getItemInHand(InteractionHand.MAIN_HAND).is(Items.SPYGLASS))
                npc.startUsingItem(InteractionHand.MAIN_HAND);
        } else {
            npc.stopUsingItem();
        }
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        if (busyTicks == 0) {
            EntityResearchStation station =npc.getStation();
            if(station == null){
                useDuration = 0;
                return;
            }
            Set<BlockPos> skyVisiblePositions = station.knownSkyVisiblePositions;
            BlockPos nearestCraftingTable = null;
            if(!station.knownCraftingTables.isEmpty())
                nearestCraftingTable = NpcUtils.sortBlockPosByDistanceToVec(station.knownCraftingTables, npc.position()).getFirst();

            if (!npc.getItemInHand(InteractionHand.MAIN_HAND).is(Items.SPYGLASS)) {
                npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
                busyTicks = 30;
                return;
            }
            float chancePositionChance = 0.4f;
            if (nearestCraftingTable != null && nearestCraftingTable.distToCenterSqr(npc.position()) < 3 && (Math.random() < 0.9 || skyVisiblePositions.isEmpty() || !npc.level().canSeeSky(npc.blockPosition().above()))) {
                lookVec = nearestCraftingTable.getCenter().add((Math.random() - 0.5) * 0.3, 0.5, (Math.random() - 0.5) * 0.3);
                busyTicks = npc.level().random.nextIntBetweenInclusive(20, 50);
                chancePositionChance = 0.2f;
                if (Math.random() < 0.5)
                    npc.playSound(SoundEvents.VILLAGER_AMBIENT, 1F, npc.getVoicePitch());
            }
            else if (Math.random() < 0.8 && npc.level().canSeeSky(npc.blockPosition().above())) {
                lookVec = npc.position().add(new Vec3(
                        Math.random() - 0.5,
                        Math.random() * 10 + 2,
                        Math.random() - 0.5
                ));
                busyTicks = npc.level().random.nextIntBetweenInclusive(50, 100);
                if (Math.random() < 0.5)
                    npc.playSound(SoundEvents.VILLAGER_AMBIENT, 1F, npc.getVoicePitch());
            } else {
                lookVec = null;
                busyTicks = npc.level().random.nextIntBetweenInclusive(30, 70);
                chancePositionChance = 0.8f;
                if (skyVisiblePositions.isEmpty()) {
                    npc.angryParticles();
                }
            }
            if (Math.random() < chancePositionChance && !skyVisiblePositions.isEmpty() && npc.getNavigation().isDone()) {
                BlockPos target = new ArrayList<>(skyVisiblePositions).get(npc.level().random.nextInt(skyVisiblePositions.size()));
                npc.moveTo(target, 1, 0.8f);
            }
        }
    }
}
