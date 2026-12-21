package trs_compat;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class AxeShapelessCraftingRecipe extends ShapelessRecipe {
    public AxeShapelessCraftingRecipe(ShapelessRecipe base) {
        super(base.getGroup(), base.category(), base.getResultItem(null), base.getIngredients());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(ItemTags.AXES)) {
                int newDamage = stack.getDamageValue() + 1;
                if (stack.isDamageableItem() && newDamage < stack.getMaxDamage()) {
                    ItemStack copy = stack.copyWithCount(1);
                    copy.setDamageValue(newDamage);
                    remaining.set(i, copy);
                } // else: axe breaks, remainder stays empty
                break;
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AXE_SHAPELESS.get();
    }

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Main.MODID);

    public static final Supplier<AxeSerializer> AXE_SHAPELESS =
            SERIALIZERS.register("axe_shapeless", AxeSerializer::new);

    public static class AxeSerializer implements RecipeSerializer<AxeShapelessCraftingRecipe> {
        private static final MapCodec<AxeShapelessCraftingRecipe> CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(AxeShapelessCraftingRecipe::new, r -> r);
        private static final StreamCodec<RegistryFriendlyByteBuf, AxeShapelessCraftingRecipe> STREAM =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(AxeShapelessCraftingRecipe::new, r -> r);

        @Override
        public MapCodec<AxeShapelessCraftingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AxeShapelessCraftingRecipe> streamCodec() {
            return STREAM;
        }
    }
}