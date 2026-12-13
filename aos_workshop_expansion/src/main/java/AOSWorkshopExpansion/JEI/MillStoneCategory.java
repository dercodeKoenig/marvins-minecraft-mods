package AOSWorkshopExpansion.JEI;


import AOSWorkshopExpansion.Main;
import AOSWorkshopExpansion.MillStone.MillstoneRecipeManager;
import ARLib.utils.RecipePart;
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

public class MillStoneCategory implements IRecipeCategory<MillstoneRecipeManager.MillstoneRecipe> {

    public static final RecipeType<MillstoneRecipeManager.MillstoneRecipe> recipeType = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "millstone_recipe"),
            MillstoneRecipeManager.MillstoneRecipe.class
    );

    public MillStoneCategory() {
    }

    @Override
    public RecipeType<MillstoneRecipeManager.MillstoneRecipe> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("MillStone Recipe");
    }

    @Override
    public int getWidth() {
        return 70;
    }

    @Override
    public int getHeight() {
        return 20;
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return null;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MillstoneRecipeManager.MillstoneRecipe recipe, IFocusGroup focuses) {

        IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.INPUT, 0, 0);
        setSlotItemsFromRecipePart(new RecipePart(recipe.inputItemId), slot);

        IRecipeSlotBuilder slotOut = builder.addSlot(RecipeIngredientRole.OUTPUT, 50, 0);
        setSlotItemsFromRecipePart(recipe.outputItem, slotOut);
    }

    @Override
    public void draw(MillstoneRecipeManager.MillstoneRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        guiGraphics.blit(
                ResourceLocation.fromNamespaceAndPath("arlib", "textures/gui/arrow_right.png"),
                25, 2,
                16, 12,
                0f, 0f,
                16, 12,
                16, 12
        );
    }
}

