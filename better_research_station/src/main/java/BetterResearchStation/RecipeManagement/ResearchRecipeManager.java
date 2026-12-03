package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;
import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.*;

public class ResearchRecipeManager extends SimpleJsonResourceReloadListener {
    public static final ResearchRecipeManager INSTANCE = new ResearchRecipeManager();

    private Map<String, ResearchRecipe> research_recipes = new HashMap<>();

    private ResearchRecipeManager() {
        super(new GsonBuilder().create(), "better_research_station/research_recipes");
    }

    public static ResearchRecipe get(String id) {
        return INSTANCE.research_recipes.get(id);
    }

    public static Collection<String> all() {
        return INSTANCE.research_recipes.keySet();
    }

    private static ResearchRecipe parse(JsonObject json) {
        ResearchRecipe goal = new ResearchRecipe();
        goal.id = GsonHelper.getAsString(json, "id");
        goal.name = GsonHelper.getAsString(json, "name");
        if (json.has("dependencies")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "dependencies")) {
                goal.dependencies.add(e.getAsString());
            }
        }
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "requirements")) {
            goal.requirements.add(RecipePart.loadFromString(e.getAsString()));
        }
        goal.speedfactor = GsonHelper.getAsFloat(json, "speedfactor", goal.speedfactor);
        if (json.has("exclude_from_crafting_animation")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "exclude_from_crafting_animation")) {
                goal.excludeFromCraftingAnimation.add(e.getAsString());
            }
        }

        return goal;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        Map<String, ResearchRecipe> loaded = new HashMap<>();
        files.forEach((id, element) -> {
            try {
                System.out.println("loading research recipe " + id);
                ResearchRecipe r = parse(GsonHelper.convertToJsonObject(element, id.toString()));
                loaded.put(r.id, r);
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
        research_recipes = new HashMap<>(loaded);
    }
}