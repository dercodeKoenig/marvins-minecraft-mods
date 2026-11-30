package advRocketry.Research.NpcGoals;

import advRocketry.BlockEntities.EntityResearchStation;
import advRocketry.Research.*;
import advRocketry.Utils.NpcUtils;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.*;

import static advRocketry.Utils.NpcUtils.knockbackOnlyCalculator;
// todo: maybe add timeout to move and abort after 30s, let it random walk again and hopefully next time it as a chest it can reach? not sure how pathfinding handles this, maybe isDone is true on stuck / last node?

public class ResearchGoal extends Goal {
    public ResearcherNPC npc;
    int busyTicks;
    long lastAbortTime = 0; // when something missing, do not run this goal again for some time
    int abortTimeout = 20 * 20;
    BlockPos lastCraftingTable = null;
    Vec3 spyGlassLookVec = null;

    public ResearchGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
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

    public void selectRandomNextAction(List<ResearcherNPC.Action> avoidActions) {
        List<ResearcherNPC.Action> possibleActions = new LinkedList<>();
        possibleActions.add(ResearcherNPC.Action.USE_CRAFTING_TABLE);
        possibleActions.add(ResearcherNPC.Action.USE_SPYGLASS);
        possibleActions.add(ResearcherNPC.Action.READ_BOOK);
        if (!getCurrentResearch().inputChain.isEmpty())
            possibleActions.add(ResearcherNPC.Action.COLLECT_MATERIALS);
        else
            possibleActions.add(ResearcherNPC.Action.COMPLETE_RESEARCH);

        possibleActions.removeAll(avoidActions);
        getCurrentResearch().currentAction = possibleActions.get(npc.level().random.nextInt(possibleActions.size()));
        getStation().setChanged();
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    public void start() {
        if (getCurrentResearch().currentAction == ResearcherNPC.Action.SIT_ANGRY)
            selectRandomNextAction(List.of());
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
        if (!npc.getItemInHand(InteractionHand.MAIN_HAND).is(advRocketry.Registry.Items.ITEM_OPEN_RESEARCH_BOOK_1.get())) {
            npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(advRocketry.Registry.Items.ITEM_OPEN_RESEARCH_BOOK_1.get()));
            if (Math.random() < 0.5)
                npc.getEntityData().set(ResearcherNPC.SITTING, true);
        }
        npc.getEntityData().set(ResearcherNPC.READING_BOOK, true);
        if (Math.random() < 1.0 / (20 * 10 * Goals.entries.get(c.id).durationFactor)) {
            selectRandomNextAction(List.of(ResearcherNPC.Action.READ_BOOK));
            npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            npc.getEntityData().set(ResearcherNPC.SITTING, false);
            npc.getEntityData().set(ResearcherNPC.READING_BOOK, false);
            return;
        }
    }

    void sitAngry(CurrentResearchRecipe c) {
        npc.getEntityData().set(ResearcherNPC.SITTING, true);
        if (Math.random() < 0.05) {
            npc.angryParticles();
        }
        if (Math.random() < 0.05) {
            npc.swing(InteractionHand.MAIN_HAND);
        }
        if (Math.random() < 1.0 / (20 * 10 * Goals.entries.get(c.id).durationFactor)) {
            selectRandomNextAction(List.of());
            npc.getEntityData().set(ResearcherNPC.SITTING, false);
            return;
        }
    }

    void useSpyglass(CurrentResearchRecipe c) {
        if (spyGlassLookVec != null) {
            npc.getLookControl().setLookAt(spyGlassLookVec);
        } else {
            npc.stopUsingItem();
        }
        if (Math.random() < 1.0 / (20 * 15 * Goals.entries.get(c.id).durationFactor)) {
            selectRandomNextAction(List.of(ResearcherNPC.Action.USE_SPYGLASS));
            npc.stopUsingItem();
            npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            spyGlassLookVec = null;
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
                spyGlassLookVec = lastCraftingTable.getCenter().add((Math.random() - 0.5) * 0.3, 0.5, (Math.random() - 0.5) * 0.3);
                busyTicks = npc.level().random.nextIntBetweenInclusive(20, 50);
                chancePositionChance = 0.2f;
            } else if (Math.random() < 0.8 && npc.level().canSeeSky(npc.blockPosition().above())) {
                npc.startUsingItem(InteractionHand.MAIN_HAND);
                spyGlassLookVec = npc.position();
                spyGlassLookVec = spyGlassLookVec.add(new Vec3(
                        Math.random() - 0.5,
                        Math.random() * 10 + 2,
                        Math.random() - 0.5
                ));
                busyTicks = npc.level().random.nextIntBetweenInclusive(50, 100);
            } else {
                spyGlassLookVec = null;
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
                spyGlassLookVec = null;
            }
        }
    }

    void collectMaterials(CurrentResearchRecipe c) {
        if (c.inputChain.isEmpty()) {
            selectRandomNextAction(List.of());
            return;
        }
        ItemStack required = c.inputChain.getFirst();
        if (required.isEmpty()) {
            c.inputChain.removeFirst();
            c.currentAction = ResearcherNPC.Action.USE_CRAFTING_TABLE;
            getStation().setChanged();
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
            if (busyTicks == 0) {
                if (Math.random() < 0.7) {
                    npc.swing(InteractionHand.MAIN_HAND);
                    if (Math.random() < 0.2) {
                        ItemStack target = Goals.entries.get(c.id).researchRequirements.get(npc.level().random.nextInt(Goals.entries.get(c.id).researchRequirements.size()));
                        npc.setItemInHand(InteractionHand.MAIN_HAND, target);
                    }
                } else {
                    npc.swing(InteractionHand.OFF_HAND);
                    if (Math.random() < 0.2) {
                        ItemStack target = Goals.entries.get(c.id).researchRequirements.get(npc.level().random.nextInt(Goals.entries.get(c.id).researchRequirements.size()));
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
                            p.getCenter().y,
                            p.getCenter().z,
                            3,
                            false,
                            Level.ExplosionInteraction.NONE
                    );
                    npc.angryParticles();
                    c.currentAction = ResearcherNPC.Action.SIT_ANGRY;
                    getStation().setChanged();
                    return;
                }
            }
            if (Math.random() < 1.0 / (20 * 10 * Goals.entries.get(c.id).durationFactor)) {
                selectRandomNextAction(List.of(ResearcherNPC.Action.USE_CRAFTING_TABLE));
                return;
            }
        } else {
            busyTicks = 20;
        }
    }

    void completeResearch(CurrentResearchRecipe c) {
        if (!c.inputChain.isEmpty()) {
            selectRandomNextAction(List.of());
            return;
        }
        if (npc.moveTo(npc.homePosition.below(), 3, 0.9f)) {
            npc.getLookControl().setLookAt(npc.homePosition.getCenter().add(0, 0.5, 0));
            npc.lookAt(EntityAnchorArgument.Anchor.FEET, npc.homePosition.getCenter());
            if (busyTicks == 0) {
                npc.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.FEATHER));
                npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WRITABLE_BOOK));
                if (Math.random() < 0.2)
                    npc.swing(InteractionHand.MAIN_HAND);
                else
                    npc.swing(InteractionHand.OFF_HAND);
                busyTicks = 10;
            }
            if (Math.random() < 1.0 / (20 * 10 * Goals.entries.get(c.id).durationFactor)) {
                EntityResearchStation station = getStation();
                station.tryCompleteReserch();
                return;
            }
        } else {
            busyTicks = 20;
        }
    }

}
