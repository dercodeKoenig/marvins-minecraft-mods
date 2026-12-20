package AOSOil;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Oil spring world generation feature.
 * <p>
 * For every chunk it is placed into (via the biome modifier jsons) it checks:
 * <ol>
 *     <li>the dimension is enabled in {@link OilConfig}</li>
 *     <li>the biome is allowed (whitelist / per biome chance)</li>
 *     <li>the random chance roll ("1 in N chunks") succeeds</li>
 *     <li>the surface is land (never generates where the surface is water)</li>
 * </ol>
 * If all checks pass it places the {@link OilSpringBlock}
 * placeholder on the surface and schedules a tick for it. The placeholder then
 * expands into the oil formation and replaces itself with oil on that tick (see
 * {@link OilSpringBlock#tick}).
 */
public class OilSpringFeature extends Feature<NoneFeatureConfiguration> {

    public OilSpringFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos pos = context.origin();
        RandomSource random = context.random();

        // 1. dimension check
        Level lvl = level.getLevel();
        String dimensionId = lvl.dimension().location().toString();
        if (!OilConfig.INSTANCE.isDimensionAllowed(dimensionId))
            return false;

        // 2. biome check
        Holder<Biome> biome = level.getBiome(pos);
        String biomeId = biome.unwrapKey()
                .map(key -> key.location().toString())
                .orElse("");
        if (!OilConfig.INSTANCE.isBiomeAllowed(biomeId))
            return false;

        // 3. chance roll ("1 in N chunks")
        if (random.nextInt(OilConfig.INSTANCE.getChanceForBiome(biomeId)) != 0)
            return false;

        // 4. land only: the surface of this column must not be covered by a fluid.
        //    This checks for ANY fluid (not just water), so dimensions whose sea is
        //    lava or a modded fluid are handled correctly as well.
        int surfaceY = Utils.findSurfaceY(level, pos.getX(), pos.getZ());
        if (surfaceY == Integer.MIN_VALUE)
            return false; // void column, no ground
        BlockPos surfacePos = new BlockPos(pos.getX(), surfaceY, pos.getZ());
        if (!level.getFluidState(surfacePos).isEmpty())
            return false; // surface is covered by a fluid (ocean/river/lake/sea of any dimension)
        BlockState surfaceState = level.getBlockState(surfacePos);
        if (surfaceState.is(Blocks.ICE) || surfaceState.is(Blocks.PACKED_ICE) || surfaceState.is(Blocks.BLUE_ICE))
            return false; // frozen ocean (ice over water)

        // place the placeholder on the surface and schedule its tick; the placeholder expands
        // into the oil formation and replaces itself with oil on that tick
        level.setBlock(surfacePos, Registry.OIL_SPRING.get().defaultBlockState(), 3);
        level.scheduleTick(surfacePos, Registry.OIL_SPRING.get(), 0);
        return true;
    }
}