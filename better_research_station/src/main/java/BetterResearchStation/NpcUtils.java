package BetterResearchStation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

public class NpcUtils {
    public static TreeSet<BlockPos> sortBlockPosByDistanceToVec(Collection<BlockPos> list, Vec3 position) {
        TreeSet<BlockPos> sorted = new TreeSet<>((o1, o2) -> {
            double d1 = o1.getCenter().distanceTo(position);
            double d2 = o2.getCenter().distanceTo(position);
            if (d1 > d2) return 1;
            if (d1 < d2) return -1;
            else {
                if(o1.getY() != o2.getY()) return (int) Math.signum(o1.getY() - o2.getY());
                else if(o1.getX() != o2.getX()) return (int) Math.signum(o1.getX() - o2.getX());
                else if(o1.getZ() != o2.getZ()) return (int) Math.signum(o1.getZ() - o2.getZ());
            }
            return 0;
        });
        sorted.addAll(list);
        return sorted;
    }
    public static TreeSet<BlockPos> sortBlockPosByDistanceToVec(Collection<BlockPos> list, Entity e) {
        Vec3 position = e.position();
        return sortBlockPosByDistanceToVec(list,position);
    }

    public static void spawnCraftingParticles(BlockPos p, ServerLevel level){
        ArrayList<ParticleOptions> particleOptions = new ArrayList<>(List.of(ParticleTypes.FLAME, ParticleTypes.SMOKE, ParticleTypes.LARGE_SMOKE, ParticleTypes.DUST_PLUME));
        Vec3 center = p.getCenter();
        level.sendParticles(
                particleOptions.get(level.random.nextInt(particleOptions.size())),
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

    public static ExplosionDamageCalculator knockbackOnlyCalculator = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return false;
        }

        @Override
        public float getKnockbackMultiplier(Entity entity) {
            return 2;
        }
    };
}
