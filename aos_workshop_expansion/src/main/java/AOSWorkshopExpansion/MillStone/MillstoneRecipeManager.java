package AOSWorkshopExpansion.MillStone;

import AOSWorkshopExpansion.Main;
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

public class MillstoneRecipeManager extends SimpleJsonResourceReloadListener implements SimpleNetworkPacket.SimpleNetworkDataReceiver {

    public static final String PACKET_ID = Main.MODID + "_MillstoneRecipeManager";
    public static final MillstoneRecipeManager INSTANCE = new MillstoneRecipeManager();

    public static Runnable jeiRunnableOnRecipeSync = null;

    public List<MillstoneRecipe> recipes = new ArrayList<>();

    public MillstoneRecipeManager() {
        super(new GsonBuilder().create(), "recipes/aos_millstone");
    }

    public static void syncRecipes(ServerPlayer p) {
        if (p != null) {
            PacketDistributor.sendToPlayer(p, new SimpleNetworkPacket(PACKET_ID, new Gson().toJson(INSTANCE.recipes)));
        }
    }

    @Override
    public void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        recipes.clear();
        files.forEach((id, element) -> {
            try {
                System.out.println("loading millstone recipe " + id);
                MillstoneRecipe r = new Gson().fromJson(element, MillstoneRecipe.class);
                if (!r.inputItemId.isEmpty()) {
                    recipes.add(r);
                    System.out.println("Created millstone recipe for input " + r.inputItemId);
                }
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
    }

    public void readClient(String data) {
        TypeToken<List<MillstoneRecipe>> token = new TypeToken<>() {
        };
        INSTANCE.recipes = new Gson().fromJson(data, token);
        System.out.println("client loaded millstone recipes:" + data);
        if (jeiRunnableOnRecipeSync != null)
            jeiRunnableOnRecipeSync.run();
    }


    public static class MillstoneRecipe {
        public String inputItemId = "";
        public RecipePart outputItem = new RecipePart("");
        public float timeRequired = 3f;
    }
}