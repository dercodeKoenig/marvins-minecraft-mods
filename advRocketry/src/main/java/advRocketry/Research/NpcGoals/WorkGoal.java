package advRocketry.Research.NpcGoals;

import advRocketry.BlockEntities.EntityResearchStation;
import advRocketry.Blocks.Seat;
import advRocketry.Research.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.*;

import static advRocketry.Research.NpcUtils.knockbackOnlyCalculator;

public class WorkGoal extends Goal {
    public ResearcherNPC npc;
    public Action action;
    int busyTicks;
    long lastAbortTime = 0; // when something missing, do not run this goal again for some time
    int abortTimeout = 20 * 30;

    Action lastCompletedAction;

    public WorkGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    public EntityResearchStation getStation() {
        if (npc.homePosition == null) return null;
        if (!(npc.level().getBlockEntity(npc.homePosition) instanceof EntityResearchStation researchStation))
            return null;
        return researchStation;
    }

    public CurrentResearch getCurrentResearch() {
        if (getStation() == null) return null;
        return getStation().currentResearch;
    }

    public void abort() {
        lastAbortTime = npc.level().getGameTime();
    }

    public boolean canUse() {
        return getCurrentResearch() != null && npc.level().getGameTime() > lastAbortTime + abortTimeout;
    }

    public void selectNewTask() {
        if (lastCompletedAction == Action.COLLECT_NEW_MATERIALS) {
            action = Action.USE_CRAFTING_TABLE;
            return;
        }
        if (lastCompletedAction == Action.COMPLETE_RESEARCH || lastCompletedAction == null) {
            action = Action.COLLECT_NEW_MATERIALS;
            return;
        }

        Set<Action> possibleTasks = new HashSet<>();
        possibleTasks.add(Action.USE_CRAFTING_TABLE);
        if (!getCurrentResearch().inputChain.isEmpty())
            possibleTasks.add(Action.COLLECT_NEW_MATERIALS);
        else
            possibleTasks.add(Action.COMPLETE_RESEARCH);

        possibleTasks.remove(action); // avoid select same action again
        action = new ArrayList<>(possibleTasks).get(npc.level().random.nextInt(possibleTasks.size()));
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    public void start() {
        selectNewTask();
    }

    public void stop() {
        npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    }

    public void tick() {
        if (busyTicks > 0) busyTicks--;

        CurrentResearch c = getCurrentResearch();
        if (c == null) return;

        if (action == Action.COLLECT_NEW_MATERIALS)
            collectMaterials(c);
        if (action == Action.USE_CRAFTING_TABLE)
            useCraftingTable(c);
        if (action == Action.COMPLETE_RESEARCH)
            completeResearch(c);
    }

    public boolean moveTo(BlockPos pos, int distance) {
        if (npc.getNavigation().getTargetPos() != pos) {
            npc.getNavigation().moveTo(pos.getCenter().x, pos.getCenter().y, pos.getCenter().z, distance, 0.9);
        }
        return npc.getNavigation().isDone();
    }

    void collectMaterials(CurrentResearch c) {
        if (c.inputChain.isEmpty()) {
            lastCompletedAction = Action.COLLECT_NEW_MATERIALS;
            selectNewTask();
            return;
        }
        ItemStack required = c.inputChain.getFirst();
        if (required.isEmpty()) {
            c.inputChain.removeFirst();
            getStation().setChanged();
            lastCompletedAction = Action.COLLECT_NEW_MATERIALS;
            selectNewTask();
            return;
        }
        for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(getStation().knownInventories, npc)) {
            IItemHandler itemhandler = npc.level().getCapability(Capabilities.ItemHandler.BLOCK, p, Direction.UP);
            if (itemhandler != null) {
                for (int i = 0; i < itemhandler.getSlots(); i++) {
                    if (ItemStack.isSameItemSameComponents(itemhandler.extractItem(i, 1, true), required)) {
                        if (moveTo(p.below(), 2)) {
                            if (busyTicks == 0) {
                                npc.lookAt(EntityAnchorArgument.Anchor.EYES, p.getCenter());
                                npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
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

    void useCraftingTable(CurrentResearch c) {
        EntityResearchStation station = getStation();
        if (station.knownCraftingTables.isEmpty()) {
            abort();
            station.setCustomInfo("Missing Crafting Table", 30 * 20);
            return;
        }
        BlockPos p = NpcUtils.sortBlockPosByDistanceToVec(station.knownCraftingTables, npc).getFirst();
        if (moveTo(p.below(), 2)) {
            if (busyTicks == 0) {
                npc.lookAt(EntityAnchorArgument.Anchor.EYES, p.getCenter());
                npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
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
                    ArrayList<ParticleOptions> particleOptions = new ArrayList<>(List.of(ParticleTypes.FLAME, ParticleTypes.SMOKE, ParticleTypes.LARGE_SMOKE, ParticleTypes.DUST_PLUME));
                    Vec3 center = p.getCenter();
                    ((ServerLevel) npc.level()).sendParticles(
                            particleOptions.get(npc.level().random.nextInt(particleOptions.size())),
                            center.x,
                            center.y + 0.5,
                            center.z,
                            5,
                            0.0,
                            0.1,
                            0.0,
                            0.05
                    );
                }
                if (Math.random() < 0.04) {
                    npc.level().explode(
                            null,
                            null,
                            knockbackOnlyCalculator,
                            p.getCenter().x,
                            p.getCenter().y + 0.5,
                            p.getCenter().z,
                            3,
                            false,
                            Level.ExplosionInteraction.NONE
                    );
                    ((ServerLevel) npc.level()).sendParticles(
                            ParticleTypes.ANGRY_VILLAGER,
                            npc.getX(),
                            npc.getEyeY() + 0.5,
                            npc.getZ(),
                            3,      // particle count
                            0.2,    // x spread
                            0.1,    // y spread
                            0.2,    // z spread
                            0.0     // speed
                    );
                    lastCompletedAction = Action.USE_CRAFTING_TABLE;
                    selectNewTask();
                    return;
                }
            }
            if (Math.random() < 1.0 / (20 * 10)) {
                lastCompletedAction = Action.USE_CRAFTING_TABLE;
                selectNewTask();
                return;
            }
        } else {
            busyTicks = 20;
        }
    }

    void completeResearch(CurrentResearch c) {
        if (!c.inputChain.isEmpty()) {
            selectNewTask();
            return;
        }
        if (moveTo(npc.homePosition.below(), 2)) {
            if (busyTicks == 0) {
                npc.lookAt(EntityAnchorArgument.Anchor.EYES, npc.homePosition.getCenter());
                npc.lookAt(EntityAnchorArgument.Anchor.FEET, npc.homePosition.getCenter());
                npc.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.PAPER));
                npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WRITABLE_BOOK));
                if (Math.random() < 0.7)
                    npc.swing(InteractionHand.MAIN_HAND);
                else
                    npc.swing(InteractionHand.OFF_HAND);
                busyTicks = 10;
            }
            if (Math.random() < 1.0 / (20 * 10)) {
                EntityResearchStation station = getStation();
                station.tryCompleteReserch();
                lastCompletedAction = WorkGoal.Action.COMPLETE_RESEARCH;
                selectNewTask();
            }
        } else {
            busyTicks = 20;
        }
    }

    public enum Action {
        COLLECT_NEW_MATERIALS,
        USE_CRAFTING_TABLE,
        COMPLETE_RESEARCH
    }
}
