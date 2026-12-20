package AOSOil;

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

    public static Supplier<Block> OIL_SPRING = BLOCKS.register("oil_spring", OilSpringBlock::new);
    public static Supplier<Feature<NoneFeatureConfiguration>> OIL_SPRING_FEATURE = FEATURES.register("oil_spring",
            () -> new OilSpringFeature(NoneFeatureConfiguration.CODEC));

    // ---------- oil fluid resolution ----------
    // This mod does NOT add its own oil fluid. It uses the first fluid it can find
    // in the existing oil / crude oil tags (e.g. from Immersive Petroleum or any
    // other oil mod). If no oil fluid exists at all, the game crashes with a clear
    // error so the misconfiguration can not go unnoticed.

    private static final TagKey<Fluid> OIL_TAG = TagKey.create(Registries.FLUID, ResourceLocation.parse("c:oil"));
    private static final TagKey<Fluid> CRUDE_OIL_TAG = TagKey.create(Registries.FLUID, ResourceLocation.parse("c:crude_oil"));
    private static Fluid resolvedOilFluid = null;

    /**
     * Returns the oil fluid used for the oil spring world generation.
     * Resolves lazily from the c:oil tag first, then from c:crude_oil, and caches
     * the result. Throws (crashing the game) if no oil fluid exists in either tag.
     */
    public static Fluid getOilFluid() {
        if (resolvedOilFluid == null) {
            resolvedOilFluid = findFirstFluidInTag(OIL_TAG);
            if (resolvedOilFluid == null) {
                resolvedOilFluid = findFirstFluidInTag(CRUDE_OIL_TAG);
            }
        }
        if (resolvedOilFluid == null) {
            throw new RuntimeException("The oil mod (aos_oil) could not find any oil fluid! "
                    + "No fluid was found in the tags c:oil or c:crude_oil. "
                    + "Install a mod that adds oil (e.g. Immersive Petroleum) or tag an existing oil fluid "
                    + "with c:oil or c:crude_oil.");
        }
        return resolvedOilFluid;
    }

    /** returns the first registered fluid that is a member of the given tag, or null */
    private static Fluid findFirstFluidInTag(TagKey<Fluid> tag) {
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (fluid.is(tag)) {
                return fluid;
            }
        }
        return null;
    }
}