package OilSprings;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class OilSpringFeature extends Feature<NoneFeatureConfiguration> {

    public OilSpringFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos pos = context.origin();
        RandomSource random = context.random();

        String dimensionId = level.getLevel().dimension().location().toString();
        if (!OilConfig.INSTANCE.isDimensionAllowed(dimensionId))
            return false;

        // topmost terrain or water block
        int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ()) - 1;
        BlockPos surfacePos = new BlockPos(pos.getX(), topY, pos.getZ());

        // biome at the surface, so cave biomes don't interfere
        Holder<Biome> biome = level.getBiome(surfacePos);
        String biomeId = biome.unwrapKey().map(key -> key.location().toString()).orElse("");
        if (!OilConfig.INSTANCE.isBiomeAllowed(biomeId))
            return false;

        if (random.nextInt(OilConfig.INSTANCE.getChanceForBiome(biomeId)) != 0)
            return false;

        // land only
        if (!level.getFluidState(surfacePos).isEmpty())
            return false;

        level.setBlock(surfacePos, Registry.OIL_SPRING.get().defaultBlockState(), 3);
        level.scheduleTick(surfacePos, Registry.OIL_SPRING.get(), 0);
        return true;
    }
}