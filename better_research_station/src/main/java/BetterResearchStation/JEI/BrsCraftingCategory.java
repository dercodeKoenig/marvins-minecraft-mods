package BetterResearchStation.JEI;

import ARLib.utils.RecipePart;
import BetterResearchStation.Main;
import BetterResearchStation.RecipeManagement.CraftingRecipe;
import BetterResearchStation.RecipeManagement.ResearchRecipe;
import BetterResearchStation.RecipeManagement.ResearchRecipeManager;
import com.mojang.blaze3d.vertex.PoseStack;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import static BetterResearchStation.Registry.ITEM_RESEARCH_STATION;

public class BrsCraftingCategory implements IRecipeCategory<CraftingRecipe> {

    public static final RecipeType<CraftingRecipe> recipeType = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "crafting_recipe"),
            CraftingRecipe.class
    );

    // a recipe part id is either a direct item id or a tag; resolve it to stacks for display
    private static ItemStack[] resolvePart(RecipePart part) {
        ResourceLocation id = ResourceLocation.tryParse(part.id);
        if (id == null) return new ItemStack[0];

        Item item = BuiltInRegistries.ITEM.get(id);
        if (item != null && item != Items.AIR) {
            return new ItemStack[]{new ItemStack(item, part.amount)};
        }

        // not an item, try as a tag
        ItemStack[] stacks = Ingredient.of(TagKey.create(Registries.ITEM, id)).getItems();
        for (ItemStack stack : stacks) {
            stack.setCount(part.amount);
        }
        return stacks;
    }

    @Override
    public RecipeType<CraftingRecipe> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("Better Research Station Crafting");
    }

    @Override
    public IDrawable getIcon() {
        return new IDrawable() {
            @Override
            public int getWidth() {
                return 18;
            }

            @Override
            public int getHeight() {
                return 18;
            }

            @Override
            public void draw(GuiGraphics guiGraphics, int xOffset, int yOffset) {
                PoseStack poseStack = guiGraphics.pose();
                poseStack.pushPose();
                poseStack.translate((float) (xOffset + 1), (float) (yOffset + 1), 200.0F);
                guiGraphics.renderItem(new ItemStack(ITEM_RESEARCH_STATION.get()), 0, 0);
                poseStack.popPose();
            }
        };
    }

    @Override
    public int getWidth() {
        return 170;
    }

    @Override
    public int getHeight() {
        return 90;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CraftingRecipe recipe, IFocusGroup focuses) {
        // required items, laid out in rows of 5 (same as the station gui)
        int n = 0;
        for (RecipePart part : recipe.requirements) {
            int x = 2 + (n % 5) * 18;
            int y = 32 + (n / 5) * 18;
            IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.INPUT, x, y);
            slot.setStandardSlotBackground();
            for (ItemStack stack : resolvePart(part)) {
                slot.addItemStack(stack);
            }
            n++;
        }

        // output
        ItemStack output = new ItemStack(recipe.getItem());
        if (!output.isEmpty()) {
            int rows = (n + 4) / 5;
            IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.OUTPUT, 120, 32 + Math.max(0, (rows - 1) * 9));
            slot.setOutputSlotBackground();
            slot.addItemStack(output);
        }
    }

    @Override
    public void draw(CraftingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        // required research
        String research = "none";
        if (recipe.dependency != null && !recipe.dependency.isEmpty()) {
            ResearchRecipe researchRecipe = ResearchRecipeManager.get(recipe.dependency);
            if (researchRecipe != null && researchRecipe.name != null && !researchRecipe.name.isEmpty()) {
                research = researchRecipe.name;
            } else {
                research = recipe.dependency;
            }
        }
        guiGraphics.drawString(
                Minecraft.getInstance().font,
                Component.literal("Research: " + research),
                2, 2,
                0xFF404040, false
        );

        // researcher requirement
        guiGraphics.drawString(
                Minecraft.getInstance().font,
                Component.literal("Researcher required: " + (recipe.requiresResearcher ? "yes" : "no")),
                2, 12,
                0xFF404040, false
        );
    }
}