package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class CraftingRecipeManager extends SimpleJsonResourceReloadListener {
    public static final CraftingRecipeManager INSTANCE = new CraftingRecipeManager();

    private Map<String, CraftingRecipe> crafting_recipes = new HashMap<>();

    private CraftingRecipeManager() {
        super(new GsonBuilder().create(), "better_research_station/crafting_recipes");
    }

    public static Collection<String> all() {
        return INSTANCE.crafting_recipes.keySet();
    }

    public static CraftingRecipe get(String id) {
        return INSTANCE.crafting_recipes.get(id);
    }

    private static CraftingRecipe parse(JsonObject json) {
        CraftingRecipe goal = new CraftingRecipe();
        goal.target = BuiltInRegistries.ITEM.get(ResourceLocation.parse(GsonHelper.getAsString(json, "target")));
        if (json.has("dependency")) {
            goal.dependency = GsonHelper.getAsString(json, "dependency");
        }
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "requirements")) {
            goal.requirements.add(RecipePart.loadFromString(e.getAsString()));
        }
        return goal;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        Map<String, CraftingRecipe> loaded = new HashMap<>();
        files.forEach((id, element) -> {
            try {
                System.out.println("loading crafting recipe " + id);
                CraftingRecipe r = parse(GsonHelper.convertToJsonObject(element, id.toString()));
                r.id = id.toString();
                loaded.put(r.id, r);
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
        crafting_recipes = new HashMap<>(loaded);
    }
}