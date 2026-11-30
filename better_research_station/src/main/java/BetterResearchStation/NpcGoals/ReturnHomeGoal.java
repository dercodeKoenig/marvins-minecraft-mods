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
            Vec3 home = npc.homePosition.getCenter();
            npc.getNavigation().moveTo(home.x, home.y, home.z, 5, 1);
        }
    }

    public void stop() {
        npc.getNavigation().stop();
    }

    public boolean requiresUpdateEveryTick() {
        return false;
    }

    public void tick() {
        if (npc.getNavigation().isDone() || npc.getRandom().nextFloat() < 0.002)
            start();
    }
}
