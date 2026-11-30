package BetterResearchStation;

import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class GoalManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    public static final GoalManager INSTANCE = new GoalManager();

    private Map<String, Goal> goals = new HashMap<>();

    private GoalManager() {
        super(GSON, "better_research_station_goals");
    }

    public static Goal get(String id) { return INSTANCE. goals.get(id); }
    public static Collection<String> all() { return INSTANCE.goals.keySet(); }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        Map<String, Goal> loaded = new HashMap<>();
        files.forEach((id, element) -> {
            try {
                loaded.put(id.toString(), parse(id, GsonHelper.convertToJsonObject(element, id.toString())));
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });

        goals = new HashMap<>(loaded);
    }

    private static Goal parse(ResourceLocation id, JsonObject json) {
        Item target = readItem(GsonHelper.getAsString(json, "target"));
        Goal goal = new Goal(id.toString(), target);

        if (json.has("dependencies")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "dependencies")) {
                goal.dependencies.add(e.getAsString());
            }
        }
        goal.researchRequirements = readStacks(json, "research_requirements");
        goal.craftingRequirements = readStacks(json, "crafting_requirements");

        goal.successProb = GsonHelper.getAsFloat(json, "success_prob", goal.successProb);
        goal.durationFactor = GsonHelper.getAsFloat(json, "duration_factor", goal.durationFactor);
        goal.forceSuccessAfterFailedAttempts =
                GsonHelper.getAsInt(json, "force_success_after_failed_attempts", goal.forceSuccessAfterFailedAttempts);
        return goal;
    }

    private static List<ItemStack> readStacks(JsonObject json, String key) {
        List<ItemStack> out = new ArrayList<>();
        if (!json.has(key)) return out;
        for (JsonElement e : GsonHelper.getAsJsonArray(json, key)) {
            JsonObject o = GsonHelper.convertToJsonObject(e, key + " entry");
            out.add(new ItemStack(readItem(GsonHelper.getAsString(o, "item")),
                    GsonHelper.getAsInt(o, "count", 1)));
        }
        return out;
    }

    private static Item readItem(String idStr) {
        ResourceLocation rl = ResourceLocation.tryParse(idStr);
        return BuiltInRegistries.ITEM.getOptional(rl)
                .orElseThrow(() -> new JsonSyntaxException("Unknown item: " + idStr));
    }
}