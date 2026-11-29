package advRocketry.Research;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.Comparator;
import java.util.TreeSet;

public class NpcUtils {
    public static TreeSet<BlockPos> sortBlockPosByDistanceToVec(Collection<BlockPos> list, Vec3 position) {
        TreeSet<BlockPos> sorted = new TreeSet<>(new Comparator<BlockPos>() {
            @Override
            public int compare(BlockPos o1, BlockPos o2) {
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
            }
        });
        sorted.addAll(list);
        return sorted;
    }
    public static TreeSet<BlockPos> sortBlockPosByDistanceToVec(Collection<BlockPos> list, Entity e) {
        Vec3 position = e.position();
        return sortBlockPosByDistanceToVec(list,position);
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
