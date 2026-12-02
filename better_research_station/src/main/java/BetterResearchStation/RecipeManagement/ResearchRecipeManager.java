package BetterResearchStation.RecipeManagement;
// TODO: entirely rework this
//         split into research and crafting
//          every research can unlock multiple crafting recipes
//          have a better item selection window with groups and ordering
//          split gui in 2 halfs, left the queue, right the required items for crafting
//          return the better research book gui with available researches left and requirements / unlocked items / researches on the right
//          simplify research view using a blockentity gui manager
//          add crafting params like speedfactor

import ARLib.utils.RecipePart;
import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
        goal.durationFactor = GsonHelper.getAsFloat(json, "duration_factor");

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