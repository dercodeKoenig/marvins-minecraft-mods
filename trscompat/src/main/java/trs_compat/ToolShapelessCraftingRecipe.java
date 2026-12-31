package trs_compat;

import AgeOfSteam.Items.ItemHammer;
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

public class ToolShapelessCraftingRecipe extends ShapelessRecipe {
    public ToolShapelessCraftingRecipe(ShapelessRecipe base) {
        super(base.getGroup(), base.category(), base.getResultItem(null), base.getIngredients());
    }

    public boolean isTool(ItemStack stack) {
        if (stack.is(ItemTags.AXES)) return true;
        if (stack.is(ItemTags.PICKAXES)) return true;
        if (stack.is(ItemTags.SHOVELS)) return true;
        if (stack.is(ItemTags.HOES)) return true;
        if (stack.getItem() instanceof ItemHammer) return true;
        return false;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (isTool(stack)) {
                int newDamage = stack.getDamageValue() + 1;
                if (stack.isDamageableItem() && newDamage < stack.getMaxDamage()) {
                    ItemStack copy = stack.copyWithCount(1);
                    copy.setDamageValue(newDamage);
                    remaining.set(i, copy);
                }
                // else: tool breaks, remainder stays empty
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return TOOL_SHAPELESS.get();
    }

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Main.MODID);

    public static final Supplier<Serializer> TOOL_SHAPELESS =
            SERIALIZERS.register("tool_shapeless", Serializer::new);

    public static class Serializer implements RecipeSerializer<ToolShapelessCraftingRecipe> {
        private static final MapCodec<ToolShapelessCraftingRecipe> CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(ToolShapelessCraftingRecipe::new, r -> r);
        private static final StreamCodec<RegistryFriendlyByteBuf, ToolShapelessCraftingRecipe> STREAM =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(ToolShapelessCraftingRecipe::new, r -> r);

        @Override
        public MapCodec<ToolShapelessCraftingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ToolShapelessCraftingRecipe> streamCodec() {
            return STREAM;
        }
    }
}