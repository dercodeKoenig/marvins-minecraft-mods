package AOSWorkshopExpansion.Sieve;

import AOSWorkshopExpansion.Main;
import ARLib.network.SimpleNetworkPacket;
import ARLib.utils.RecipePartWithProbability;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class SieveRecipeManager extends SimpleJsonResourceReloadListener implements SimpleNetworkPacket.SimpleNetworkDataReceiver {

    public static final String PACKET_ID = Main.MODID + "_SieveRecipeManager";
    public static final SieveRecipeManager INSTANCE = new SieveRecipeManager();

    public static Runnable jeiRunnableOnRecipeSync = null;

    public List<SieveRecipe> recipes = new ArrayList<>();

    public SieveRecipeManager() {
        super(new GsonBuilder().create(), "recipes/aos_sieve");
    }

    public static void syncRecipes(ServerPlayer p) {
        if (p != null) {
            PacketDistributor.sendToPlayer(p, new SimpleNetworkPacket(PACKET_ID, new Gson().toJson(INSTANCE.recipes)));
        }
    }

    public void addRecipe(SieveRecipe r) {
        for (RecipePartWithProbability i : r.outputItems)
            if (i.p == 0)
                i.p = 1;
        if (r.inputItemId.isEmpty()) return;
        if (r.requiredMesh.isEmpty()) return;

        for (SieveRecipe i : recipes) {
            if (Objects.equals(i.inputItemId, r.inputItemId) && Objects.equals(r.requiredMesh, i.requiredMesh)) {
                i.outputItems.addAll(r.outputItems);
                System.out.println("Added " + r.outputItems.size() + " outputs to sieve recipe for input: " + r.inputItemId + ", " + r.requiredMesh);
                return;
            }
        }
        recipes.add(r);
        System.out.println("Created sieve recipe for input: " + r.inputItemId + ", " + r.requiredMesh + " with " + r.outputItems.size() + " output items");
    }

    @Override
    public void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        recipes.clear();
        files.forEach((id, element) -> {
            try {
                System.out.println("loading sieve recipe " + id);
                SieveRecipe r = new Gson().fromJson(element, SieveRecipe.class);
                addRecipe(r);
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
    }

    public void readClient(String data) {
        TypeToken<List<SieveRecipe>> token = new TypeToken<>() {
        };
        INSTANCE.recipes = new Gson().fromJson(data, token);
        System.out.println("client loaded sieve recipes:" + data);
        if (jeiRunnableOnRecipeSync != null)
            jeiRunnableOnRecipeSync.run();
    }

    public static class SieveRecipe {
        public String inputItemId = "";
        public List<RecipePartWithProbability> outputItems = new ArrayList<>();
        public float timeRequired = 3f;
        public float additionalResistance = 10f;
        public String requiredMesh = "";
    }
}