package BetterResearchStation.NpcGoals;


import BetterResearchStation.CurrentResearchRecipe;
import BetterResearchStation.EntityResearchStation;
import BetterResearchStation.NpcUtils;
import BetterResearchStation.ResearcherNPC;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;

import static BetterResearchStation.Registry.ITEM_OPEN_RESEARCH_BOOK_1;

public class ReadBookGoal extends Goal {

    public ResearcherNPC npc;
    public int busyTicks;
    public int useDuration;
    public Vec3 lookVec;

    public ReadBookGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean canUse() {
        return (Math.random() < 0.001);
    }

    public boolean canContinueToUse() {
        return useDuration > 0;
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
        npc.getEntityData().set(ResearcherNPC.SITTING, false);
        npc.getEntityData().set(ResearcherNPC.READING_BOOK, false);
    }

    public void tick() {
        if (busyTicks > 0) busyTicks--;
        useDuration--;

        if(!npc.getNavigation().isDone())
            return;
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
    }
}
