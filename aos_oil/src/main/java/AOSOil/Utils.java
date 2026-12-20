package AOSOil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;

public class Utils {

    /**
     * Finds the y level of the highest non air block in the column (x, z), using the
     * dimension's own min/max build height (never hardcoded values).
     * Returns {@link Integer#MIN_VALUE} if the column has no ground at all (void).
     */
    public static int findSurfaceY(LevelReader level, int x, int z) {
        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
            if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }
}