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

    public static String getIdFor(Item item) {
        for (CraftingRecipe i : INSTANCE.crafting_recipes.values()) {
            if (i.target.equals(item)) {
                return i.id;
            }
        }
        return null;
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
        goal.speedFactor = GsonHelper.getAsFloat(json, "speedfactor",goal.speedFactor);
        if (json.has("exclude_from_crafting_animation")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "exclude_from_crafting_animation")) {
                goal.excludeFromCraftingAnimation.add(e.getAsString());
            }
        }
        return goal;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        crafting_recipes.clear();
        files.forEach((id, element) -> {
            try {
                System.out.println("loading crafting recipe " + id);
                CraftingRecipe r = parse(GsonHelper.convertToJsonObject(element, id.toString()));
                r.id = id.toString();
                if (getIdFor(r.target) != null)
                    throw new RuntimeException("target item for " + r.id + "is already defined in another recipe");
                crafting_recipes.put(r.id, r);
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
    }
}