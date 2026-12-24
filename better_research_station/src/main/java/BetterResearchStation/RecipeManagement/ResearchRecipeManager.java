package BetterResearchStation.RecipeManagement;

import ARLib.network.SimpleNetworkPacket;
import ARLib.utils.RecipePart;
import BetterResearchStation.Main;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class ResearchRecipeManager extends SimpleJsonResourceReloadListener implements SimpleNetworkPacket.SimpleNetworkDataReceiver {
    public static final String PACKET_ID = Main.MODID + "_ResearchRecipeManager";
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
        if (json.has("required_advancements")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "required_advancements")) {
                goal.requiredAdvancements.add(e.getAsString());
            }
        }
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "requirements")) {
            goal.requirements.add(RecipePart.loadFromString(e.getAsString()));
        }
        goal.speedFactor = GsonHelper.getAsFloat(json, "speed_factor", goal.speedFactor);
        goal.requiresResearcher = GsonHelper.getAsBoolean(json, "requires_researcher", goal.requiresResearcher);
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

    public void readClient(String data) {
        TypeToken<List<ResearchRecipe>> t = new TypeToken<>() {};
        Map<String, ResearchRecipe> new_recipes = new HashMap<>();
        for (ResearchRecipe r : new Gson().fromJson(data, t)) {
            new_recipes.put(r.id, r);
        }
        research_recipes = new_recipes;
        System.out.println("client synced " + research_recipes.size() + " research recipes");
    }

    public void syncRecipesToPlayer(ServerPlayer p) {
        String data = new Gson().toJson(research_recipes.values());
        PacketDistributor.sendToPlayer(p, new SimpleNetworkPacket(PACKET_ID, data));
    }
}