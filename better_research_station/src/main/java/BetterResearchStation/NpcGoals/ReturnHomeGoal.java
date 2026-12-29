package BetterResearchStation.NpcGoals;

import BetterResearchStation.ResearcherNPC;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class ReturnHomeGoal extends Goal {

    public ResearcherNPC npc;

    public ReturnHomeGoal(ResearcherNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public boolean canUse() {
        return this.npc.getRandom().nextFloat() < 0.005 && npc.homePosition != null && npc.homePosition.distManhattan(npc.blockPosition()) > 16;
    }

    public boolean canContinueToUse() {
        return npc.homePosition != null && npc.homePosition.distManhattan(npc.blockPosition()) > 10;
    }

    public void start() {
        if (npc.homePosition != null) {
            npc.moveTo(npc.homePosition, 5, 0.9f);
        }
    }

    public void stop() {
        npc.getNavigation().stop();
    }

    public boolean requiresUpdateEveryTick() {
        return false;
    }

    public void tick() {
        if (npc.getRandom().nextFloat() < 0.001)
            start();
    }
}
