package BetterResearchStation.Utils;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathComputationType;

import java.util.HashSet;
import java.util.LinkedList;

public class FloodscanBlockSearch {
    public Level level;
    public BlockPos startPos;
    public LinkedList<BlockPos> queue;
    public HashSet<BlockPos> reachablePositions;
    public HashSet<BlockPos> targetPositions;
    public int maxDistance;

    public void reset(BlockPos startPos, Level level, int maxDistance) {
        this.level = level;
        this.startPos = startPos;
        this.maxDistance = maxDistance;
        queue = new LinkedList<>();
        queue.add(startPos);
        reachablePositions = new HashSet<>();
        targetPositions = new HashSet<>();
    }

    public boolean hasWork(){
        return queue != null && !queue.isEmpty();
    }

    public void tick() {
        if (hasWork()) {
            BlockPos current = queue.pollFirst();
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        BlockPos next = current.offset(x, y, z);
                        if (!reachablePositions.contains(next) && next.distManhattan(startPos) <= maxDistance) {
                            if (isNodeValid(level, next, current)) {
                                queue.add(next);
                                reachablePositions.add(next);
                            }
                        }
                    }
                }
            }
            checkTargetBlocksAround(level, current);
        }
    }

    public void checkTargetBlocksAround(Level l, BlockPos pos) {
        // maybe overwrite this
        // default non diagonal at y and y + 1
        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                BlockPos target = pos.offset(x, y, 0);
                if (isTargetBlock(l, target))
                    targetPositions.add(target);
            }
            for (int z = -1; z <= 1; z++) {
                BlockPos target = pos.offset(0, y, z);
                if (isTargetBlock(l, target))
                    targetPositions.add(target);
            }
        }
    }

    public boolean isTargetBlock(Level level, BlockPos target) {
        // maybe overwrite this
        return false;
    }

    public boolean isNodeValid(Level level, BlockPos to, BlockPos from) {
        // maybe overwrite this
        // default 2 block tall npc navigation

        // target pos must be 2 blocks tall & both pathfindable
        if (!level.getBlockState(to).isPathfindable(PathComputationType.LAND) || !level.getBlockState(to.above()).isPathfindable(PathComputationType.LAND))
            return false;

        // target must have ground support
        if (level.getBlockState(to.below()).isPathfindable(PathComputationType.LAND))
            return false;

        // need to jump
        if (to.getY() == from.getY() + 1 && !level.getBlockState(from.above().above()).isPathfindable(PathComputationType.LAND))
            return false;
        // need to drop
        if (to.getY() == from.getY() - 1 && !level.getBlockState(to.above().above()).isPathfindable(PathComputationType.LAND))
            return false;

        // no diagonal movement
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        if (dx != 0 && dz != 0)
            return false;

        return true;
    }
}
