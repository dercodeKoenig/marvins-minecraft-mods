package BetterResearchStation.NpcGoals;


import ARLib.utils.ItemUtils;
import ARLib.utils.RecipePart;
import BetterResearchStation.*;
import BetterResearchStation.BlockEntities.EntityResearchStation;
import BetterResearchStation.BlockEntities.EntityStationBase;
import BetterResearchStation.RecipeManagement.CurrentResearchRecipe;
import BetterResearchStation.RecipeManagement.ResearchRecipeManager;
import BetterResearchStation.Utils.NpcUtils;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

import static BetterResearchStation.Utils.NpcUtils.knockbackOnlyCalculator;

public class ResearchGoal extends Goal {

    public ResearcherNPC npc;
    int busyTicks;
    long lastAbortTime = 0;
    int abortTimeout = 20 * 20;
    int actionTickTime = 0;
    Vec3 lookVec = null;
    Map<ResearcherNPC.Action, Integer> ACTION_WEIGHTS = new HashMap<>();

    public ResearchGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));

        ACTION_WEIGHTS.put(ResearcherNPC.Action.USE_CRAFTING_TABLE, 2);
        ACTION_WEIGHTS.put(ResearcherNPC.Action.USE_SPYGLASS, 1);
        ACTION_WEIGHTS.put(ResearcherNPC.Action.READ_BOOK, 2);
    }

    public EntityResearchStation getStation() {
        if (npc.getStation() instanceof EntityResearchStation station)
            return station;
        return null;
    }

    public void setAction(ResearcherNPC.Action action) {
        getCurrentResearch().currentAction = action;
        actionTickTime = 0;
        npc.getStation().setChanged();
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
        boolean shouldAdvanceStep = Math.random() < ResearchRecipeManager.get(getCurrentResearch().id).speedFactor;
        if (shouldAdvanceStep) {
            if (!getCurrentResearch().inputChain.isEmpty())
                setAction(ResearcherNPC.Action.COLLECT_MATERIALS);
            else
                setAction(ResearcherNPC.Action.FINALIZE);
        } else {
            setAction(NpcUtils.pickWeightedAction(ACTION_WEIGHTS, getCurrentResearch().currentAction, npc));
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
        if (c.currentAction == ResearcherNPC.Action.FINALIZE)
            completeResearch(c);
        if (c.currentAction == ResearcherNPC.Action.USE_SPYGLASS)
            useSpyglass(c);
        if (c.currentAction == ResearcherNPC.Action.READ_BOOK)
            readBook(c);
        if (c.currentAction == ResearcherNPC.Action.SIT_ANGRY)
            sitAngry(c);
    }

    void readBook(CurrentResearchRecipe c) {
        npc.sharedReadBookGoal.tick();
        if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 5 * 20) {
            selectRandomNextAction();
            npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            npc.getEntityData().set(ResearcherNPC.SITTING, false);
            npc.getEntityData().set(ResearcherNPC.READING_BOOK, false);
            return;
        }
    }

    void useSpyglass(CurrentResearchRecipe c) {
        npc.sharedUseSpyglassGoal.tick();
        if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 10 * 20) {
            selectRandomNextAction();
            npc.stopUsingItem();
            npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            lookVec = null;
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

    void collectMaterials(CurrentResearchRecipe c) {
        if (c.inputChain.isEmpty()) {
            selectRandomNextAction();
            return;
        }
        RecipePart required = c.inputChain.getFirst();
        if (required.amount <= 0) {
            c.inputChain.removeFirst();
            setAction(ResearcherNPC.Action.USE_CRAFTING_TABLE);
            return;
        }
        for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(npc.getStation().knownInventories, npc.position())) {
            IItemHandler itemhandler = npc.level().getCapability(Capabilities.ItemHandler.BLOCK, p, Direction.UP);
            if (itemhandler != null) {
                for (int i = 0; i < itemhandler.getSlots(); i++) {
                    ItemStack canExtract = itemhandler.extractItem(i, 1, true);
                    if (ItemUtils.matches(required.id, canExtract)) {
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

    void useCraftingTable(CurrentResearchRecipe c) {
        EntityStationBase station = npc.getStation();
        if (station.knownCraftingTables.isEmpty()) {
            abort();
            station.setCustomInfo("Missing Crafting Table", 30 * 20);
            return;
        }
        BlockPos p = NpcUtils.sortBlockPosByDistanceToVec(station.knownCraftingTables, npc.position()).getFirst();
        List<String> excludes = ResearchRecipeManager.get(c.id).excludeFromCraftingAnimation;
        List<ItemStack> craftingInputs = c.collectedItems.stream().filter(i -> excludes.stream().noneMatch(s -> ItemUtils.matches(s, i))).toList();

        if (npc.moveTo(p.below(), 3, 0.9f)) {
            npc.getLookControl().setLookAt(p.getCenter().add(0, 0.5, 0));
            npc.lookAt(EntityAnchorArgument.Anchor.FEET, p.getCenter());
            if (Math.random() < 1.0 / (20 * 5) && actionTickTime > 5 * 20) {
                selectRandomNextAction();
                return;
            }
            if (busyTicks == 0) {
                NpcUtils.useCraftingTableAnimationTick(npc, craftingInputs, p);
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
                    npc.angryParticles();
                    setAction(ResearcherNPC.Action.SIT_ANGRY);
                    return;
                }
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
                station.CompleteReserch();
                npc.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                npc.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                return;
            }
            if (busyTicks == 0) {
                npc.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Registry.ITEM_IRON_QUILL.get()));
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
