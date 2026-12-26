package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;

import java.util.ArrayList;
import java.util.List;

public class ResearchRecipe {
    public String id; // research id
    public String name; // display name
    public List<String> dependencies = new ArrayList<>(); // research dependencies
    public List<String> requiredAdvancements = new ArrayList<>(); // advancements the player must have completed before this research can start
    public List<RecipePart> requirements = new ArrayList<>(); // item requirements
    public float speedFactor = 0.5f; // chance to choose action that advanced progress vs doing random shit in npc mode
    public boolean requiresResearcher = false; // if true, quilling wont work, a npc is required
    public boolean hideUntilDependenciesFilled = false; // if true, this research is hidden from the research view until ALL dependencies are researched (no "about to become available" preview)
    public List<String> excludeFromCraftingAnimation = new ArrayList<>(); // maybe a recipe requires gold / food / payment that the researcher should not smash on the crafting table
}
