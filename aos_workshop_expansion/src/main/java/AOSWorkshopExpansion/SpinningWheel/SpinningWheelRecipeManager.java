package AOSWorkshopExpansion.SpinningWheel;

import AOSWorkshopExpansion.Main;
import ARLib.network.SimpleNetworkPacket;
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

public class SpinningWheelRecipeManager extends SimpleJsonResourceReloadListener implements SimpleNetworkPacket.SimpleNetworkDataReceiver {

    public static final String PACKET_ID = Main.MODID + "_SpinningWheelRecipeManager";
    public static final SpinningWheelRecipeManager INSTANCE = new SpinningWheelRecipeManager();

    public static Runnable jeiRunnableOnRecipeSync = null;

    public List<SpinningWheelRecipe> recipes = new ArrayList<>();

    public SpinningWheelRecipeManager() {
        super(new GsonBuilder().create(), "recipes/aos_spinning_wheel");
    }

    public static void syncRecipes(ServerPlayer p) {
        if (p != null) {
            PacketDistributor.sendToPlayer(p, new SimpleNetworkPacket(PACKET_ID, new Gson().toJson(INSTANCE.recipes)));
        }
    }

    public void addRecipe(SpinningWheelRecipe r) {
        for (RecipePartWithProbability i : r.outputItems)
            if (i.p == 0)
                i.p = 1;
        if (r.inputItem.p == 0)
            r.inputItem.p = 1;
        if (r.inputItem.id.isEmpty()) return;
        recipes.add(r);
        System.out.println("Created spinning wheel recipe for input: " + r.inputItem.id + " with " + r.outputItems.size() + " output items");
    }

    @Override
    public void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        recipes.clear();
        files.forEach((id, element) -> {
            try {
                System.out.println("loading spinning wheel recipe " + id);
                SpinningWheelRecipe r = new Gson().fromJson(element, SpinningWheelRecipe.class);
                addRecipe(r);
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
    }

    public void readClient(String data) {
        TypeToken<List<SpinningWheelRecipe>> token = new TypeToken<>() {
        };
        INSTANCE.recipes = new Gson().fromJson(data, token);
        System.out.println("client loaded spinning wheel recipes:" + data);
        if (jeiRunnableOnRecipeSync != null)
            jeiRunnableOnRecipeSync.run();
    }

    public static class SpinningWheelRecipe {
        public RecipePartWithProbability inputItem = new RecipePartWithProbability("");
        public List<RecipePartWithProbability> outputItems = new ArrayList<>();
        public float timeRequired = 3f;
        public float additionalResistance = 5f;
    }
}