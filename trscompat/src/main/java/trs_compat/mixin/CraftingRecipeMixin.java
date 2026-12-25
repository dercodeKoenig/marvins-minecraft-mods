package trs_compat.mixin;

import BetterResearchStation.RecipeManagement.CraftingRecipe;
import blusunrize.immersiveengineering.api.IEApiDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CraftingRecipe.class)
public abstract class CraftingRecipeMixin {

    private static final ResourceLocation BLUEPRINT_ITEM = ResourceLocation.parse("immersiveengineering:blueprint");
    private static final String TRS_BLUEPRINTS = "trs_blueprints";

    @Inject(method = "getItem", at = @At("HEAD"))
    private void trscompat$stampBlueprintComponent(CallbackInfoReturnable<ItemStack> cir) {
        CraftingRecipe self = (CraftingRecipe) (Object) this;
        if (self.cachedItem != null)
            return;
        ResourceLocation rl = ResourceLocation.parse(self.targetItem.id);
        if (rl.getNamespace().equals(TRS_BLUEPRINTS)) {
            String component = rl.getPath();
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(BLUEPRINT_ITEM), self.targetItem.amount);
            stack.set(IEApiDataComponents.BLUEPRINT_TYPE, component);
            self.cachedItem = stack;
        }
    }
}