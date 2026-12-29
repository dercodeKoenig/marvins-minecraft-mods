package OilSprings;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;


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
        String biomeId = biome.unwrapKey().get().location().toString();
        if (!OilConfig.INSTANCE.isBiomeAllowed(biomeId))
            return false;

        // 3. chance roll ("1 in N chunks")
        if (random.nextInt(OilConfig.INSTANCE.getChanceForBiome(biomeId)) != 0)
            return false;

        // 4. land only: i dont want oil to mix with water. it is messy to pump
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ()) - 1;
        BlockPos surfacePos = new BlockPos(pos.getX(), surfaceY, pos.getZ());
        if (!level.getFluidState(surfacePos).isEmpty())
            return false;

        // place the placeholder on the surface and schedule its tick; the placeholder expands
        // into the oil formation and replaces itself with oil on that tick
        level.setBlock(surfacePos, Registry.OIL_SPRING.get().defaultBlockState(), 3);
        level.scheduleTick(surfacePos, Registry.OIL_SPRING.get(), 0);
        return true;
    }
}