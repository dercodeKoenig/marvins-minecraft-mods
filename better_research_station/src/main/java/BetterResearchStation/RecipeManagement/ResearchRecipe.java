package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ResearchRecipe {
    public String id;
    public String name;
    public List<String> dependencies = new ArrayList<>(); // research dependencies, TODO: add advancements as dependency
    public List<RecipePart> requirements = new ArrayList<>(); // item requirements
    public float durationFactor = 0.3f; // chance to choose action that advanced progress vs doing random shit
    public ResearchRecipe(){}
}
