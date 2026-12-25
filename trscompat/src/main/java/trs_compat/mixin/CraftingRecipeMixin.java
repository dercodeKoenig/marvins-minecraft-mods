package trs_compat.mixin;

import BetterResearchStation.RecipeManagement.CraftingRecipe;
import blusunrize.immersiveengineering.api.IEApiDataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stamps IE blueprint category components onto items produced by Better Research Station.
 *
 * BRS {@link CraftingRecipe#getItem()} builds a bare {@code new ItemStack(item, amount)} with
 * no data components. IE decides which workbench category a blueprint unlocks from the
 * {@code immersiveengineering:blueprint} data component ({@link IEApiDataComponents#BLUEPRINT_TYPE}),
 * defaulting to "invalid_blueprint" when it is absent - so a BRS-produced blueprint would show
 * nothing at the Engineer's Workbench.
 *
 * We inject at the RETURN of {@code getItem()} and stamp the component based on the BRS recipe
 * id, which is the json file's resource location
 * (e.g. {@code better_research_station:crafting_recipes/blueprint_components}).
 *
 * Supporting another blueprint = one more entry in {@link #trscompat$blueprintCategory}
 * plus the matching BRS crafting recipe json.
 */
@Mixin(CraftingRecipe.class)
public abstract class CraftingRecipeMixin {

    @Inject(method = "getItem", at = @At("RETURN"))
    private void trscompat$stampBlueprintComponent(CallbackInfoReturnable<ItemStack> cir) {
        CraftingRecipe self = (CraftingRecipe) (Object) this;
        String category = trscompat$blueprintCategory(self.id);
        if (category != null)
            cir.getReturnValue().set(IEApiDataComponents.BLUEPRINT_TYPE, category);
    }

    /**
     * Maps BRS recipe ids to IE blueprint categories (the {@code immersiveengineering:blueprint}
     * component value). The id's last path segment is the crafting_recipes json file name, so
     * {@code better_research_station:crafting_recipes/blueprint_components} -> "components".
     *
     * Add entries here as more blueprints are supported. IE's known categories include:
     * components, molds, bullet, specialBullet, bannerpatterns, automatons, electrode, warning_sign.
     */
    private static String trscompat$blueprintCategory(String recipeId) {
        String file = recipeId.substring(recipeId.lastIndexOf('/') + 1);
        if (file.equals("blueprint_components"))
            return "components";
        return null;
    }
}