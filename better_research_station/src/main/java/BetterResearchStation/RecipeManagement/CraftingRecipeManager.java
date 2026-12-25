package BetterResearchStation.RecipeManagement;

import ARLib.network.SimpleNetworkPacket;
import ARLib.utils.RecipePart;
import BetterResearchStation.Main;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class CraftingRecipeManager extends SimpleJsonResourceReloadListener implements SimpleNetworkPacket.SimpleNetworkDataReceiver {
    public static final String PACKET_ID = Main.MODID + "_CraftingRecipeManager";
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

    public static String getIdFor(ItemStack stack) {
        for (CraftingRecipe i : INSTANCE.crafting_recipes.values()) {
            if (ItemStack.isSameItemSameComponents(stack, i.getItem())) {
                return i.id;
            }
        }
        return null;
    }

    private static CraftingRecipe parse(JsonObject json) {
        CraftingRecipe goal = new CraftingRecipe();
        goal.targetItem = RecipePart.loadFromString(GsonHelper.getAsString(json, "target"));
        if (json.has("dependency")) {
            goal.dependency = GsonHelper.getAsString(json, "dependency");
        }
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "requirements")) {
            goal.requirements.add(RecipePart.loadFromString(e.getAsString()));
        }
        goal.speedFactor = GsonHelper.getAsFloat(json, "speed_factor", goal.speedFactor);
        goal.groupId = GsonHelper.getAsInt(json, "group_id", goal.groupId);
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
        crafting_recipes.clear();
        files.forEach((id, element) -> {
            try {
                System.out.println("loading crafting recipe " + id);
                CraftingRecipe r = parse(GsonHelper.convertToJsonObject(element, id.toString()));
                r.id = id.toString();
                if (getIdFor(r.getItem()) != null)
                    throw new RuntimeException("target item (" + r.getItem() + ") for " + r.id + "is already defined in another recipe");
                crafting_recipes.put(r.id, r);
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
    }

    public void readClient(String data) {
        if (data.equals("reset")) {
            crafting_recipes.clear();
            return;
        }
        CraftingRecipe r = new Gson().fromJson(data, CraftingRecipe.class);
        crafting_recipes.put(r.id, r);
        System.out.println("client synced crafting recipe:" + r.id + "  (" + crafting_recipes.size() + ") total recipes");
    }

    public void syncRecipesToPlayer(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new SimpleNetworkPacket(PACKET_ID, "reset"));
        for (CraftingRecipe r : new ArrayList<>(crafting_recipes.values())) {
            PacketDistributor.sendToPlayer(p, new SimpleNetworkPacket(PACKET_ID, new Gson().toJson(r)));
        }
    }
}