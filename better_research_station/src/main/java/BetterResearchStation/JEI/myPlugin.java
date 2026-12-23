package BetterResearchStation.JEI;

import BetterResearchStation.Main;
import BetterResearchStation.RecipeManagement.CraftingRecipe;
import BetterResearchStation.RecipeManagement.CraftingRecipeManager;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class myPlugin implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(Main.MODID, "plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new BrsCraftingCategory());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<CraftingRecipe> recipes = new ArrayList<>();
        for (String id : CraftingRecipeManager.all()) {
            CraftingRecipe r = CraftingRecipeManager.get(id);
            if (r != null) recipes.add(r);
        }
        registration.addRecipes(BrsCraftingCategory.recipeType, recipes);
    }
}