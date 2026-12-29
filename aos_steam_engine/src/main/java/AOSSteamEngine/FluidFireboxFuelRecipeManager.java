package AOSSteamEngine;

import ARLib.network.SimpleNetworkPacket;
import ARLib.utils.ItemUtils;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FluidFireboxFuelRecipeManager extends SimpleJsonResourceReloadListener implements SimpleNetworkPacket.SimpleNetworkDataReceiver {

    public static final String PACKET_ID = Main.MODID + "_FluidFireboxFuelRecipeManager";
    public static final FluidFireboxFuelRecipeManager INSTANCE = new FluidFireboxFuelRecipeManager();

    public List<FluidFireboxFuelRecipe> recipes = new ArrayList<>();

    public FluidFireboxFuelRecipeManager() {
        super(new GsonBuilder().create(), "recipes/fluid_firebox_fuels");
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
                System.out.println("loading fluid firebox fuel recipe " + id);
                FluidFireboxFuelRecipe r = new Gson().fromJson(element, FluidFireboxFuelRecipe.class);
                if (r != null && !r.fluid.isEmpty()) {
                    recipes.add(r);
                    System.out.println("Created fluid firebox fuel recipe for " + r.fluid);
                }
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        });
    }

    public void readClient(String data) {
        TypeToken<List<FluidFireboxFuelRecipe>> token = new TypeToken<>() {
        };
        INSTANCE.recipes = new Gson().fromJson(data, token);
        System.out.println("client loaded fluid firebox fuel recipes:" + data);
    }

    // first recipe whose fluid (tag or id) matches the given stack, or null
    public FluidFireboxFuelRecipe getRecipe(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        for (FluidFireboxFuelRecipe r : recipes) {
            if (ItemUtils.matches(r.fluid, stack)) return r;
        }
        return null;
    }

    // a single liquid fuel recipe, loaded from data/<namespace>/recipes/fluid_firebox_fuels/*.json
    // the fluid field accepts a fluid tag (e.g. "c:crude_oil") or a direct fluid id (e.g. "minecraft:lava"),
    // resolved through ARLib.utils.ItemUtils.matches
    public static class FluidFireboxFuelRecipe {
        public String fluid = "";            // fluid tag or fluid id
        public double joulesPerTick = 0;     // joules added per burn tick while this fuel is burning
        public double burnTicksPerMb = 0;    // burn ticks granted per 1 mb of fuel consumed
    }
}