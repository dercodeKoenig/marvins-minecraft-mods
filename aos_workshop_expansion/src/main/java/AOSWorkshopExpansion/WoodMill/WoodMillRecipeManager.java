package AOSWorkshopExpansion.WoodMill;

import AOSWorkshopExpansion.Main;
import AOSWorkshopExpansion.Sieve.SieveRecipeManager;
import AOSWorkshopExpansion.SpinningWheel.SpinningWheelRecipeManager;
import ARLib.network.SimpleNetworkPacket;
import ARLib.utils.RecipePart;
import ARLib.utils.RecipePartWithProbability;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class WoodMillRecipeManager extends SimpleJsonResourceReloadListener implements SimpleNetworkPacket.SimpleNetworkDataReceiver {

    public static final String PACKET_ID = Main.MODID + "_WoodMillRecipeManager";
    public static final WoodMillRecipeManager INSTANCE = new WoodMillRecipeManager();

    public static Runnable jeiRunnableOnRecipeSync = null;

    public List<WoodMillRecipe> recipes = new ArrayList<>();

    public WoodMillRecipeManager() {
        super(new GsonBuilder().create(), "recipes/aos_woodmill");
    }

    public static void syncRecipes(ServerPlayer p) {
        if (p != null) {
            PacketDistributor.sendToPlayer(p, new SimpleNetworkPacket(PACKET_ID, new Gson().toJson(INSTANCE.recipes)));
        }
    }

    public void addRecipe(WoodMillRecipe r) {
        for (RecipePartWithProbability i : r.outputItems)
            if (i.p == 0)
                i.p = 1;
        if (r.inputItemId.isEmpty()) return;
        for (WoodMillRecipe i : recipes) {
            if (Objects.equals(i.inputItemId, r.inputItemId)) {
                i.outputItems.addAll(r.outputItems);
                System.out.println("Added " + r.outputItems.size() + " outputs to woodmill recipe for input: " + r.inputItemId);
                return;
            }
        }
        recipes.add(r);
        System.out.println("Created woodmill recipe for input: " + r.inputItemId + " with " + r.outputItems.size() + " output items");
    }

    @Override
    public void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        recipes.clear();
        files.forEach((id, element) -> {
            try {
                System.out.println("loading woodmill recipe " + id);
                WoodMillRecipe r = new Gson().fromJson(element, WoodMillRecipe.class);
                addRecipe(r);
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
    }

    public void readClient(String data) {
        TypeToken<List<WoodMillRecipe>> token = new TypeToken<>() {
        };
        INSTANCE.recipes = new Gson().fromJson(data, token);
        System.out.println("client loaded spinning wheel recipes:" + data);
        if (jeiRunnableOnRecipeSync != null)
            jeiRunnableOnRecipeSync.run();
    }


    public static class WoodMillRecipe {
        public String inputItemId = "";
        public List<RecipePartWithProbability> outputItems = new ArrayList<>();
        public float additionalResistance = 10f;
    }
}