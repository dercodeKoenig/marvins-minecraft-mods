package AOSSteamEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.List;

public class Utils {
    public static double SB_CONSTANT = 0.0000000567;
    public static TagKey<Fluid> steamKey = TagKey.create(Registries.FLUID, ResourceLocation.parse("c:steam"));

    public static double getBiomeTemp(Biome b) {
        // assuming biome temp is in range -2 to 2
        // frozen peaks at 0.7 -> -17.5
        // dessert 2 -> 50
        return 273.15 + 20 + (b.getBaseTemperature() - 0.8) * 25;
    }

    public static boolean isSteam(FluidStack stack) {
        return stack.is(steamKey);
    }
}
