package trs_compat;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class SugarcaneRecipe extends ToolShapelessCraftingRecipe {
    public SugarcaneRecipe(ShapelessRecipe base) {
        super(base);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(Items.SUGAR_CANE)) {
                remaining.set(i, new ItemStack(Main.FIBER_MASH.get()));
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SUGARCANE_SHAPELESS.get();
    }

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Main.MODID);

    public static final Supplier<Serializer> SUGARCANE_SHAPELESS =
            SERIALIZERS.register("sugarcane", Serializer::new);

    public static class Serializer implements RecipeSerializer<SugarcaneRecipe> {
        private static final MapCodec<SugarcaneRecipe> CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(SugarcaneRecipe::new, r -> r);
        private static final StreamCodec<RegistryFriendlyByteBuf, SugarcaneRecipe> STREAM =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(SugarcaneRecipe::new, r -> r);

        @Override
        public MapCodec<SugarcaneRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SugarcaneRecipe> streamCodec() {
            return STREAM;
        }
    }
}