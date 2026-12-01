package BetterResearchStation.NpcGoals;


import BetterResearchStation.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.*;

import static BetterResearchStation.NpcUtils.knockbackOnlyCalculator;
import static BetterResearchStation.Registry.ITEM_OPEN_RESEARCH_BOOK_1;

public class ResearchGoal extends Goal {

    public ResearcherNPC npc;
    int busyTicks;
    long lastAbortTime = 0;
    int abortTimeout = 20 * 20;
    int actionTickTime = 0;
    BlockPos lastCraftingTable = null;
    Vec3 lookVec = null;
    Map<ResearcherNPC.Action, Integer> ACTION_WEIGHTS = new HashMap<>();

    public ResearchGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));

        ACTION_WEIGHTS.put(ResearcherNPC.Action.USE_CRAFTING_TABLE, 2);
        ACTION_WEIGHTS.put(ResearcherNPC.Action.USE_SPYGLASS, 1);
        ACTION_WEIGHTS.put(ResearcherNPC.Action.READ_BOOK, 2);
    }

    public ResearcherNPC.Action pickWeightedAction(ResearcherNPC.Action exclude) {
        int totalWeight = 0;
        for (Map.Entry<ResearcherNPC.Action, Integer> entry : ACTION_WEIGHTS.entrySet()) {
            if (entry.getKey() != exclude) {
                totalWeight += entry.getValue();
            }
        }
        int roll = npc.level().random.nextInt(totalWeight);
        for (Map.Entry<ResearcherNPC.Action, Integer> entry : ACTION_WEIGHTS.entrySet()) {
            if (entry.getKey() == exclude) continue;
            roll -= entry.getValue();
            if (roll < 0) {
                return entry.getKey();
            }
        }

        throw new IllegalStateException("Unreachable: weights exhausted");
    }

    public void setAction(ResearcherNPC.Action action) {
        getCurrentResearch().currentAction = action;
        actionTickTime = 0;
        getStation().setChanged();
    }

    public EntityResearchStation getStation() {
        if (npc.homePosition == null) return null;
        if (!(npc.level().getBlockEntity(npc.homePosition) instanceof EntityResearchStation researchStation))
            return null;
        return researchStation;
    }

    public CurrentResearchRecipe getCurrentResearch() {
        if (getStation() == null) return null;
        return getStation().currentResearch;
    }

    public void abort() {
        lastAbortTime = npc.level().getGameTime();
    }

    public boolean canUse() {
        return getCurrentResearch() != null && npc.level().getGameTime() > lastAbortTime + abortTimeout;
    }

    public void selectRandomNextAction() {
        boolean shouldAdvanceStep = Math.random() < GoalManager.get(getCurrentResearch().id).durationFactor;

        if (shouldAdvanceStep) {
            if (!getCurrentResearch().inputChain.isEmpty())
                setAction(ResearcherNPC.Action.COLLECT_MATERIALS);
            else
                setAction(ResearcherNPC.Action.COMPLETE_RESEARCH);
        } else {
            setAction(pickWeightedAction(getCurrentResearch().currentAction));
        }
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    public void start() {
        if (getCurrentResearch().currentAction == ResearcherNPC.Action.SIT_ANGRY)
            selectRandomNextAction();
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

        CurrentResearchRecipe c = getCurrentResearch();
        if (c == null) return;

        if (c.currentAction == ResearcherNPC.Action.COLLECT_MATERIALS)
            collectMaterials(c);
        if (c.currentAction == ResearcherNPC.Action.USE_CRAFTING_TABLE)
            useCraftingTable(c);
        if (c.currentAction == ResearcherNPC.Action.COMPLETE_RESEARCH)
            completeResearch(c);
        if (c.currentAction == ResearcherNPC.Action.USE_SPYGLASS)
            useSpyglass(c);
        if (c.currentAction == ResearcherNPC.Action.READ_BOOK)
            readBook(c);
        if (c.currentAction == ResearcherNPC.Action.SIT_ANGRY)
            sitAngry(c);
    }

    void readBook(CurrentResearchRecipe c) {
        if (lookVec != null)
            npc.getLookControl().setLookAt(lookVec);
        if (busyTicks == 0)
            lookVec = null;
        if (Math.random() < 0.08) {
            Vec3 forward = npc.getLookAngle().normalize();
            Vec3 side = new Vec3(-forward.z, 0.0D, forward.x).normalize();
            double forwardDist = 1.5D + Math.random() * 2.5D;
            double sideOffset = (Math.random() - 0.5D) * 1.0D;
            double yOffset = (Math.random() - 0.5D) * 0.6D;

            lookVec = npc.getEyePosition()
                    .add(forward.scale(forwardDist))
                    .add(side.scale(sideOffset))
                    .add(0.0D, yOffset, 0.0D);

            busyTicks = npc.level().random.nextInt(20, 40);
        }

        if (!npc.getItemInHand(InteractionHand.MAIN_HAND).is(ITEM_OPEN_RESEARCH_BOOK_1.get())) {
            npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ITEM_OPEN_RESEARCH_BOOK_1.get()));
            if (Math.random() < 0.5)
                npc.getEntityData().set(ResearcherNPC.SITTING, true);
        }
        npc.getEntityData().set(ResearcherNPC.READING_BOOK, true);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        if (Math.random() < 0.005)
            npc.playSound(SoundEvents.BOOK_PAGE_TURN, 1F, npc.getVoicePitch());
        if (Math.random() < 0.01)
            npc.playSound(SoundEvents.VILLAGER_AMBIENT, 1F, npc.getVoicePitch());

        if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 5 * 20) {
            selectRandomNextAction();
            npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            npc.getEntityData().set(ResearcherNPC.SITTING, false);
            npc.getEntityData().set(ResearcherNPC.READING_BOOK, false);
            return;
        }
    }

    void sitAngry(CurrentResearchRecipe c) {
        if (lookVec != null)
            npc.getLookControl().setLookAt(lookVec);
        if (busyTicks == 0)
            lookVec = null;
        if (Math.random() < 0.08) {
            Vec3 forward = npc.getLookAngle().normalize();
            Vec3 side = new Vec3(-forward.z, 0.0D, forward.x).normalize();
            double forwardDist = 1.5D + Math.random() * 2.5D;
            double sideOffset = (Math.random() - 0.5D) * 2.0D;
            double yOffset = (Math.random() - 0.35D) * 1.2D;

            lookVec = npc.getEyePosition()
                    .add(forward.scale(forwardDist))
                    .add(side.scale(sideOffset))
                    .add(0.0D, yOffset, 0.0D);

            busyTicks = npc.level().random.nextInt(3, 10);
        }

        npc.getEntityData().set(ResearcherNPC.SITTING, true);
        if (Math.random() < 0.05) {
            npc.angryParticles();
            npc.playSound(SoundEvents.VILLAGER_NO, 1.0F, npc.getVoicePitch());
        }
        if (Math.random() < 0.05) {
            npc.swing(InteractionHand.MAIN_HAND);
        }
        if (Math.random() < 1.0 / (20 * 3) && actionTickTime > 2 * 20) {
            selectRandomNextAction();
            npc.getEntityData().set(ResearcherNPC.SITTING, false);
            return;
        }
    }

    void useSpyglass(CurrentResearchRecipe c) {
        if (lookVec != null) {
            npc.getLookControl().setLookAt(lookVec);
        } else {
            npc.stopUsingItem();
        }
        if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 10 * 20) {
            selectRandomNextAction();
            npc.stopUsingItem();
            npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            lookVec = null;
            return;
        }
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        if (busyTicks == 0) {
            Set<BlockPos> skyVisiblePositions = getStation().knownSkyVisiblePositions;
            if (!npc.getItemInHand(InteractionHand.MAIN_HAND).is(Items.SPYGLASS)) {
                npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
                busyTicks = 30;
                return;
            }
            float chancePositionChance = 0.4f;
            if (lastCraftingTable != null && lastCraftingTable.distToCenterSqr(npc.position()) < 3 && (Math.random() < 0.9 || skyVisiblePositions.isEmpty() || !npc.level().canSeeSky(npc.blockPosition().above()))) {
                npc.startUsingItem(InteractionHand.MAIN_HAND);
                lookVec = lastCraftingTable.getCenter().add((Math.random() - 0.5) * 0.3, 0.5, (Math.random() - 0.5) * 0.3);
                busyTicks = npc.level().random.nextIntBetweenInclusive(20, 50);
                chancePositionChance = 0.2f;
                if (Math.random() < 0.5)
                    npc.playSound(SoundEvents.VILLAGER_AMBIENT, 1F, npc.getVoicePitch());
            } else if (Math.random() < 0.8 && npc.level().canSeeSky(npc.blockPosition().above())) {
                npc.startUsingItem(InteractionHand.MAIN_HAND);
                lookVec = npc.position();
                lookVec = lookVec.add(new Vec3(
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
                    npc.angryParticles();
                }
            }
            if (Math.random() < chancePositionChance && !skyVisiblePositions.isEmpty() && npc.getNavigation().isDone()) {
                BlockPos target = new ArrayList<>(skyVisiblePositions).get(npc.level().random.nextInt(skyVisiblePositions.size()));
                npc.moveTo(target, 1, 0.8f);
            }
        }
    }

    void collectMaterials(CurrentResearchRecipe c) {
        if (c.inputChain.isEmpty()) {
            selectRandomNextAction();
            return;
        }
        ItemStack required = c.inputChain.getFirst();
        if (required.isEmpty()) {
            c.inputChain.removeFirst();
            setAction(ResearcherNPC.Action.USE_CRAFTING_TABLE);
            return;
        }
        for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(getStation().knownInventories, npc)) {
            IItemHandler itemhandler = npc.level().getCapability(Capabilities.ItemHandler.BLOCK, p, Direction.UP);
            if (itemhandler != null) {
                for (int i = 0; i < itemhandler.getSlots(); i++) {
                    if (ItemStack.isSameItemSameComponents(itemhandler.extractItem(i, 1, true), required)) {
                        if (npc.moveTo(p.below(), 3, 0.9f)) {
                            npc.getLookControl().setLookAt(p.getCenter());
                            npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
                            if (busyTicks == 0) {
                                npc.swing(InteractionHand.MAIN_HAND);
                                npc.setItemInHand(InteractionHand.MAIN_HAND, required.copy());
                                npc.playSound(SoundEvents.ITEM_PICKUP, 0.3F, npc.getVoicePitch());
                                itemhandler.extractItem(i, 1, false);
                                c.inputChain.getFirst().shrink(1);
                                getStation().setChanged();
                                busyTicks = 20;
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
        getStation().setCustomInfo("Missing " + required.getItem(), 30 * 20);
    }

    void useCraftingTable(CurrentResearchRecipe c) {
        EntityResearchStation station = getStation();
        if (station.knownCraftingTables.isEmpty()) {
            abort();
            station.setCustomInfo("Missing Crafting Table", 30 * 20);
            return;
        }
        BlockPos p = NpcUtils.sortBlockPosByDistanceToVec(station.knownCraftingTables, npc).getFirst();
        if (npc.moveTo(p.below(), 3, 0.9f)) {
            npc.getLookControl().setLookAt(p.getCenter().add(0, 0.5, 0));
            npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
            lastCraftingTable = p;
            if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 5 * 20) {
                selectRandomNextAction();
                return;
            }
            if (busyTicks == 0) {
                if (Math.random() < 0.7) {
                    npc.swing(InteractionHand.MAIN_HAND);
                    if (Math.random() < 0.6)
                        npc.playSound(SoundEvents.WOOD_HIT, 1F, npc.getVoicePitch());
                    if (Math.random() < 0.3) {
                        ItemStack target = GoalManager.get(c.id).researchRequirements.get(npc.level().random.nextInt(GoalManager.get(c.id).researchRequirements.size()));
                        npc.setItemInHand(InteractionHand.MAIN_HAND, target);
                    }
                } else {
                    npc.swing(InteractionHand.OFF_HAND);
                    if (Math.random() < 0.6)
                        npc.playSound(SoundEvents.ANVIL_HIT, 1F, npc.getVoicePitch());
                    if (Math.random() < 0.5) {
                        ItemStack target = GoalManager.get(c.id).researchRequirements.get(npc.level().random.nextInt(GoalManager.get(c.id).researchRequirements.size()));
                        npc.setItemInHand(InteractionHand.OFF_HAND, target);
                    }
                }
                busyTicks = npc.level().random.nextIntBetweenInclusive(5, 15);
                if (Math.random() < 0.1) {
                    NpcUtils.spawnCraftingParticles(p, (ServerLevel) npc.level());
                }
                if (Math.random() < 0.02) {
                    npc.level().explode(
                            null,
                            null,
                            knockbackOnlyCalculator,
                            p.getCenter().x,
                            p.getCenter().y + 0.6,
                            p.getCenter().z,
                            3,
                            false,
                            Level.ExplosionInteraction.NONE
                    );
                    npc.angryParticles();
                    setAction(ResearcherNPC.Action.SIT_ANGRY);
                    return;
                }
            }
        } else {
            busyTicks = 20;
        }
    }

    void completeResearch(CurrentResearchRecipe c) {
        if (!c.inputChain.isEmpty()) {
            selectRandomNextAction();
            return;
        }
        if (npc.moveTo(npc.homePosition.below(), 3, 0.9f)) {
            npc.getLookControl().setLookAt(npc.homePosition.getCenter().add(0, 0.5, 0));
            npc.lookAt(EntityAnchorArgument.Anchor.FEET, npc.homePosition.getCenter());
            if (Math.random() < 1.0 / (20 * 10)) {
                EntityResearchStation station = getStation();
                station.tryCompleteReserch();
                npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                return;
            }
            if (busyTicks == 0) {
                npc.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.FEATHER));
                npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAPER));
                if (Math.random() < 0.2)
                    npc.swing(InteractionHand.MAIN_HAND);
                else
                    npc.swing(InteractionHand.OFF_HAND);
                busyTicks = 10;
            }
        } else {
            busyTicks = 20;
        }
    }

}
