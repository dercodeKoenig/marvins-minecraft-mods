package EMI;

import blusunrize.immersiveengineering.api.crafting.StackWithChance;
import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;

public class SurfaceDepositFeature extends Feature<NoneFeatureConfiguration> {
    public SurfaceDepositFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private record Output(Block block, float weight) {}

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ServerLevel server = level.getLevel();
        RandomSource random = ctx.random();

        MineralVein vein = findVein(server, new ChunkPos(ctx.origin()));
        if (vein == null) return false;
        MineralMix mix = vein.getMineral(server);
        if (mix == null) return false;
        List<Output> outputs = resolve(mix);
        if (outputs.isEmpty()) return false;

        // chunk middle, so anything within 23 blocks is writable
        ChunkPos chunk = new ChunkPos(ctx.origin());
        int cx = chunk.getMinBlockX() + 8, cz = chunk.getMinBlockZ() + 8;

        disc(level, random, outputs, cx, cz);                       // reaches ~18
        for (int i = 8 + random.nextInt(5); i > 0; i--)             // reaches 10
            cluster(level, random, outputs, cx + random.nextInt(19) - 9, cz + random.nextInt(19) - 9);
        for (int i = 6 + random.nextInt(3); i > 0; i--)             // reaches 13
            boulder(level, random, outputs, cx + random.nextInt(25) - 12, cz + random.nextInt(25) - 12);

        // outlying patches, reaching at most 23
        for (int i = 10 + random.nextInt(5); i > 0; i--) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = 16 + random.nextDouble() * 5.5;
            patch(level, random, outputs,
                    cx + (int) Math.round(Math.cos(angle) * dist),
                    cz + (int) Math.round(Math.sin(angle) * dist));
        }

        ExtraMineralIndicators.LOGGER.debug("Deposit {} at {} {}", vein.getMineralName(), cx, cz);
        return true;
    }

    private void boulder(WorldGenLevel level, RandomSource random, List<Output> outputs, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 && dz != 0 && random.nextBoolean()) continue;
                BlockPos top = ground(level, x + dx, z + dz, outputs);
                if (top == null) continue;
                int height = dx == 0 && dz == 0 ? 2 : random.nextInt(2);
                for (int h = 1; h <= height; h++) {
                    BlockPos pos = top.above(h);
                    if (!level.getBlockState(pos).canBeReplaced()) break;
                    put(level, pos, random.nextInt(4) == 0
                            ? pick(random, outputs).defaultBlockState()
                            : base(random, outputs));
                }
            }
        }
    }

    private void disc(WorldGenLevel level, RandomSource random, List<Output> outputs, int cx, int cz) {
        int radius = 10 + random.nextInt(5);
        double a = random.nextDouble() * 6.28, b = random.nextDouble() * 6.28;
        for (int dx = -19; dx <= 19; dx++)
            for (int dz = -19; dz <= 19; dz++) {
                double angle = Math.atan2(dz, dx);
                double edge = radius + 2.4 * Math.sin(3 * angle + a) + 1.6 * Math.sin(5 * angle + b);
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > edge || (dist > edge - 1.5 && random.nextBoolean())) continue;
                BlockPos top = ground(level, cx + dx, cz + dz, outputs);
                if (top == null) continue;
                int depth = dist < edge * 0.5 ? 3 + random.nextInt(2) : 2;
                column(level, random, outputs, top, depth);
            }
    }

    // rock on top, with some of the deposit mixed in below the surface
    private void column(WorldGenLevel level, RandomSource random, List<Output> outputs, BlockPos top, int depth) {
        for (int d = 0; d < depth; d++) {
            BlockPos pos = top.below(d);
            if (!isGround(level.getBlockState(pos), outputs)) break; // don't fill caves
            BlockState state = d > 0 && random.nextInt(5) == 0
                    ? pick(random, outputs).defaultBlockState()
                    : base(random, outputs);
            put(level, pos, state);
        }
    }

    private void cluster(WorldGenLevel level, RandomSource random, List<Output> outputs, int x, int z) {
        Block ore = pick(random, outputs);
        for (int i = 4 + random.nextInt(4); i > 0; i--) {
            BlockPos top = ground(level, x + random.nextInt(3) - 1, z + random.nextInt(3) - 1, outputs);
            if (top == null) continue;
            int depth = 2 + random.nextInt(3);
            for (int d = 0; d < depth && isGround(level.getBlockState(top.below(d)), outputs); d++)
                put(level, top.below(d), ore.defaultBlockState());
            if (random.nextInt(4) == 0 && level.getBlockState(top.above()).canBeReplaced())
                put(level, top.above(), ore.defaultBlockState());
        }
    }

    private void patch(WorldGenLevel level, RandomSource random, List<Output> outputs, int x, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 && dz != 0 && random.nextBoolean()) continue;
                BlockPos top = ground(level, x + dx, z + dz, outputs);
                if (top != null) column(level, random, outputs, top, 2);
            }
    }

    // walk down past trees and plants to real terrain (river and sea beds count)
    private static BlockPos ground(WorldGenLevel level, int x, int z, List<Output> outputs) {
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        // the WG heightmap ignores blocks we placed ourselves, so step up first
        while (pos.getY() < y + 4 && isGround(level.getBlockState(pos.above()), outputs)) pos.move(Direction.UP);
        for (int i = 0; i < 10; i++, pos.move(Direction.DOWN))
            if (isGround(level.getBlockState(pos), outputs)) return pos.immutable();
        return null;
    }

    private static boolean isGround(BlockState s, List<Output> outputs) {
        if (s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.TERRACOTTA)
                || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Tags.Blocks.ORES)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SNOW_BLOCK)
                || s.is(Blocks.SANDSTONE) || s.is(Blocks.COBBLESTONE)
                || s.is(Blocks.MOSSY_COBBLESTONE))
            return true;
        for (Output o : outputs)
            if (s.is(o.block())) return true;
        return false;
    }

    private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.ensureCanWrite(pos)) return;
        level.setBlock(pos, state, 2);
        // clear plants left on top
        for (BlockPos up = pos.above(); ; up = up.above()) {
            BlockState s = level.getBlockState(up);
            if (s.isAir() || !s.canBeReplaced() || !s.getFluidState().isEmpty()) break;
            level.setBlock(up, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static BlockState base(RandomSource random, List<Output> outputs) {
        Block main = outputs.get(0).block();
        boolean soft = main == Blocks.CLAY || main == Blocks.GRAVEL
                || main.defaultBlockState().is(BlockTags.SAND);
        int roll = random.nextInt(20);
        if (soft) return (roll < 12 ? main : Blocks.COARSE_DIRT).defaultBlockState();
        Block b = roll < 7 ? Blocks.STONE
                : roll < 12 ? Blocks.COBBLESTONE
                : roll < 17 ? Blocks.ANDESITE
                : roll < 19 ? Blocks.GRAVEL
                : Blocks.MOSSY_COBBLESTONE;
        return b.defaultBlockState();
    }

    private static Block pick(RandomSource random, List<Output> outputs) {
        float total = 0;
        for (Output o : outputs) total += o.weight();
        float roll = random.nextFloat() * total;
        for (Output o : outputs) {
            roll -= o.weight();
            if (roll <= 0) return o.block();
        }
        return outputs.get(0).block();
    }

    private static List<Output> resolve(MineralMix mix) {
        List<Output> result = new ArrayList<>();
        for (StackWithChance out : mix.outputs) {
            ItemStack stack = out.stack().get();
            if (out.chance() > 0 && stack.getItem() instanceof BlockItem item)
                result.add(new Output(stoneVariant(item.getBlock()), out.chance()));
        }
        return result;
    }

    // IE may hand us the deepslate ore; swap it for the stone one
    private static Block stoneVariant(Block block) {
        var tags = block.builtInRegistryHolder().tags()
                .filter(t -> t.location().getNamespace().equals("c")
                        && t.location().getPath().startsWith("ores/"))
                .toList();
        for (var tag : tags)
            for (var holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag))
                if (holder.value().defaultBlockState().is(Tags.Blocks.ORES_IN_GROUND_STONE))
                    return holder.value();
        return block;
    }

    private static MineralVein findVein(ServerLevel server, ChunkPos chunk) {
        var veins = ExcavatorHandler.getMineralVeinList();
        synchronized (veins) {
            for (MineralVein v : veins.get(server.dimension()))
                if (v.getPos().x() >> 4 == chunk.x && v.getPos().z() >> 4 == chunk.z)
                    return v;
        }
        return null;
    }
}