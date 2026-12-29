package OilSprings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class Registry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(BuiltInRegistries.BLOCK, Main.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Main.MODID);

    private static final TagKey<Fluid> OIL_TAG = TagKey.create(Registries.FLUID, ResourceLocation.parse("c:oil"));
    private static final TagKey<Fluid> CRUDE_OIL_TAG = TagKey.create(Registries.FLUID, ResourceLocation.parse("c:crude_oil"));

    public static Supplier<Block> OIL_SPRING = BLOCKS.register("oil_spring", OilSpringBlock::new);
    public static Supplier<Feature<NoneFeatureConfiguration>> OIL_SPRING_FEATURE = FEATURES.register("oil_spring", () -> new OilSpringFeature(NoneFeatureConfiguration.CODEC));
    private static Fluid resolvedOilFluid = null;

    public static Fluid getOilFluid() {
        if (resolvedOilFluid == null) {
            resolvedOilFluid = findFirstFluidInTag(OIL_TAG);
            if (resolvedOilFluid == null) {
                resolvedOilFluid = findFirstFluidInTag(CRUDE_OIL_TAG);
            }
        }
        if (resolvedOilFluid == null) {
            throw new RuntimeException("Oil Springs Mod could not find oil fluid. it looks in tags c:oil and c:crude_oil");
        }
        return resolvedOilFluid;
    }

    private static Fluid findFirstFluidInTag(TagKey<Fluid> tag) {
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (fluid.is(tag) && fluid.isSource(fluid.defaultFluidState())) {
                return fluid;
            }
        }
        return null;
    }
}