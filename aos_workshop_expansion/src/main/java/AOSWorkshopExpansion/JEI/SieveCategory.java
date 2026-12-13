package AOSWorkshopExpansion.JEI;


import AOSWorkshopExpansion.Main;
import AOSWorkshopExpansion.Sieve.SieveRecipeManager;
import ARLib.utils.RecipePart;
import ARLib.utils.RecipePartWithProbability;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

import static AOSWorkshopExpansion.JEI.Utils.setSlotItemsFromRecipePart;

public class SieveCategory implements IRecipeCategory<SieveRecipeManager.SieveRecipe> {

    public static final RecipeType<SieveRecipeManager.SieveRecipe> recipeType = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "sieve_recipe"),
            SieveRecipeManager.SieveRecipe.class
    );

    public SieveCategory() {
    }

    @Override
    public RecipeType<SieveRecipeManager.SieveRecipe> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("Sieve Recipe");
    }

    @Override
    public int getWidth() {
        return 140;
    }

    @Override
    public int getHeight() {
        return 120;
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return null;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SieveRecipeManager.SieveRecipe recipe, IFocusGroup focuses) {

        IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.INPUT, 50, 0);
        setSlotItemsFromRecipePart(new RecipePart(recipe.inputItemId), slot);

        IRecipeSlotBuilder slotMesh = builder.addSlot(RecipeIngredientRole.INPUT, 70, 0);
        setSlotItemsFromRecipePart(new RecipePart(recipe.requiredMesh, 1), slotMesh);

        int n = 0;
        int w = 7;
        for (RecipePartWithProbability r : recipe.outputItems) {
            int x = n % w * 18 + 10;
            int y = n / w * 18 + 40;
            IRecipeSlotBuilder slotOutput = builder.addSlot(RecipeIngredientRole.OUTPUT, x, y);
            setSlotItemsFromRecipePart(r, slotOutput);
            n++;
        }
    }

    @Override
    public void draw(SieveRecipeManager.SieveRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        guiGraphics.blit(
                ResourceLocation.fromNamespaceAndPath("arlib", "textures/gui/arrow_down.png"),
                63, 20,
                12, 12,
                0f, 0f,
                12, 16,
                12, 16
        );
    }
}

