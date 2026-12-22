package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;

import java.util.ArrayList;
import java.util.List;

public class ResearchRecipe {
    public String id;
    public String name;
    public List<String> dependencies = new ArrayList<>(); // research dependencies
    public List<String> requiredAdvancements = new ArrayList<>(); // advancements the player must have completed before this research can start
    public List<RecipePart> requirements = new ArrayList<>(); // item requirements
    public float speedFactor = 0.3f; // chance to choose action that advanced progress vs doing random shit
    public boolean requiresResearcher = false;
    public List<String> excludeFromCraftingAnimation = new ArrayList<>(); // maybe a recipe requires gold / food / payment that the researcher should not smash on the crafting table
}
