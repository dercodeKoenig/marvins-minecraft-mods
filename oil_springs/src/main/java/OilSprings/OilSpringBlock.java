package OilSprings;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.Deque;

public class OilSpringBlock extends Block {

    private static final int CHAMBER_MIN_Y = -20;
    private static final int CHAMBER_MAX_Y = 20;
    private static final int CHAMBER_RADIUS_MIN = 16;
    private static final int CHAMBER_RADIUS_MAX = 32;
    private static final double NOISE_RADIUS_STRETCH = 0.3;
    private static final int NOISE_Y_WOBBLE = 4;
    /** max height difference under and around a lake */
    private static final int LAKE_MAX_SLOPE = 2;

    public OilSpringBlock() {
        super(Properties.of());
    }

    private static double smoothNoise(double x, double y, double z) {
        double a = Math.sin(x * 0.13 + y * 0.07) * Math.cos(z * 0.11 + x * 0.05);
        double b = Math.sin(y * 0.17 + z * 0.09) * Math.cos(x * 0.06 + y * 0.04);
        double c = Math.sin(z * 0.15 + x * 0.10) * Math.cos(y * 0.05 + z * 0.08);
        return (a + b + c) / 3.0;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState oil = Registry.getOilFluid().defaultFluidState().createLegacyBlock();

        placeChamber(level, pos, random, oil);
        placeLake(level, pos, random, oil);
        placeColumn(level, pos, random, oil);
    }

    private void placeChamber(ServerLevel level, BlockPos pos, RandomSource random, BlockState oil) {
        int radius = random.nextIntBetweenInclusive(CHAMBER_RADIUS_MIN, CHAMBER_RADIUS_MAX);
        int reach = (int) Math.ceil(radius * (1.0 + NOISE_RADIUS_STRETCH));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        for (int y = CHAMBER_MIN_Y - NOISE_Y_WOBBLE; y <= CHAMBER_MAX_Y + NOISE_Y_WOBBLE; y++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    p.set(pos.getX() + dx, y, pos.getZ() + dz);

                    double n = smoothNoise(p.getX(), y, p.getZ());
                    boolean inside = Math.sqrt(dx * dx + dz * dz) < radius * (1.0 + NOISE_RADIUS_STRETCH * n)
                            && y >= CHAMBER_MIN_Y + NOISE_Y_WOBBLE * n
                            && y <= CHAMBER_MAX_Y + NOISE_Y_WOBBLE * n;

                    if (inside && !level.getBlockState(p).is(Blocks.BEDROCK))
                        level.setBlock(p, oil, 3);
                }
            }
        }
    }

    private void placeLake(ServerLevel level, BlockPos pos, RandomSource random, BlockState oil) {
        int radius = random.nextIntBetweenInclusive(2, 4);
        int rim = radius + 2;
        int[][] ground = new int[rim * 2 + 1][rim * 2 + 1];
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        // 1. survey the lake and its rim
        for (int dx = -rim; dx <= rim; dx++) {
            for (int dz = -rim; dz <= rim; dz++) {
                if (Math.sqrt(dx * dx + dz * dz) > radius + 1.5)
                    continue;
                int y = findGround(level, pos.getX() + dx, pos.getZ() + dz);
                p.set(pos.getX() + dx, y + 1, pos.getZ() + dz);
                if (!level.getFluidState(p).isEmpty())
                    return;
                ground[dx + rim][dz + rim] = y;
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
        }
        if (max - min > LAKE_MAX_SLOPE)
            return;

        // 2. make sure nothing can leak through caves or overhangs
        for (int dx = -rim; dx <= rim; dx++) {
            for (int dz = -rim; dz <= rim; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > radius + 1.5)
                    continue;
                // under the lake: check the floor. around it: check the wall
                int checkY = d <= radius + 0.5 ? min - 1 : min;
                p.set(pos.getX() + dx, checkY, pos.getZ() + dz);
                if (!level.getBlockState(p).blocksMotion())
                    return;
            }
        }

        // 3. dig and fill
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (Math.sqrt(dx * dx + dz * dz) > radius + 0.5)
                    continue;
                int top = ground[dx + rim][dz + rim];
                // remove trees standing where the lake goes
                for (int y = min + 1; y <= top + 2; y++) {
                    p.set(pos.getX() + dx, y, pos.getZ() + dz);
                    if (level.getBlockState(p).is(BlockTags.LOGS))
                        fellTree(level, p);
                }
                // clear terrain above the oil, plus any plant or snow on top
                for (int y = min + 1; y <= top + 1; y++) {
                    p.set(pos.getX() + dx, y, pos.getZ() + dz);
                    if (y <= top || level.getBlockState(p).canBeReplaced())
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
                p.set(pos.getX() + dx, min, pos.getZ() + dz);
                level.setBlock(p, oil, 3);
            }
        }
    }

    /** highest solid block, ignoring trees */
    private int findGround(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(
                x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);

        while (p.getY() > level.getMinBuildHeight()) {
            BlockState s = level.getBlockState(p);
            if (s.blocksMotion() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS))
                break;
            p.move(0, -1, 0);
        }
        return p.getY();
    }

    private void placeColumn(ServerLevel level, BlockPos pos, RandomSource random, BlockState oil) {
        int topY = pos.getY() + random.nextIntBetweenInclusive(5, 15);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        // starts low enough to always connect with the chamber, and replaces the placeholder
        for (int y = CHAMBER_MAX_Y - NOISE_Y_WOBBLE; y <= topY; y++) {
            p.set(pos.getX(), y, pos.getZ());
            level.setBlock(p, oil, 3);
        }
        level.setBlock(pos, oil, 3);
    }

    private void fellTree(ServerLevel level, BlockPos start) {
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start.immutable());
        int removed = 0;

        while (!queue.isEmpty() && removed < 256) {
            BlockPos p = queue.poll();
            if (!level.getBlockState(p).is(BlockTags.LOGS))
                continue;
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            removed++;

            // includes diagonals, for branches
            for (BlockPos next : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (level.getBlockState(next).is(BlockTags.LOGS))
                    queue.add(next.immutable());
            }
        }
    }
}