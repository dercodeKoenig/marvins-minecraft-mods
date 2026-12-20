package AOSSteamEngine;


import AOSSteamEngine.BlockEntities.EntitySteamEngine;
import AOSSteamEngine.Renderer.RenderSteamEngine;
import AOSSteamEngine.Renderer.RenderSteamEngineCrankshaft;
import ARLib.network.SimpleNetworkPacket;
import BetterPipes.PipeBase.EntityPipe;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.io.IOException;

@Mod(Main.MODID)
public class Main {

    public static final String MODID = "aos_steam_engine";

    public Main(IEventBus modEventBus, ModContainer modContaine) throws IOException {
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerFluidTypes);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(this::registerEntityRenderers);
        modEventBus.addListener(this::loadComplete);

        Registry.BLOCKS.register(modEventBus);
        Registry.ITEMS.register(modEventBus);
        Registry.BLOCK_ENTITIES.register(modEventBus);
        Registry.FLUIDS.register(modEventBus);
        Registry.FLUID_TYPES.register(modEventBus);
        Registry.SOUND_EVENTS.register(modEventBus);

        NeoForge.EVENT_BUS.addListener(Main::addReloadListener);
        NeoForge.EVENT_BUS.addListener(Main::onDatapackSync);

        SimpleNetworkPacket.registerReceiver(FluidFireboxFuelRecipeManager.PACKET_ID, FluidFireboxFuelRecipeManager.INSTANCE);
    }

    public static void addReloadListener(AddReloadListenerEvent e) {
        e.addListener(FluidFireboxFuelRecipeManager.INSTANCE);
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        for (ServerPlayer p : event.getRelevantPlayers().toList()) {
            FluidFireboxFuelRecipeManager.syncRecipes(p);
        }
    }


    public void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // use renderer::new and not new xyz() or server crashes
        event.registerBlockEntityRenderer(Registry.ENTITY_STEAM_PIPE.get(), BetterPipes.PipeBase.RenderPipe::new);
        event.registerBlockEntityRenderer(Registry.ENTITY_STEAM_ENGINE.get(), RenderSteamEngine::new);
        event.registerBlockEntityRenderer(Registry.ENTITY_STEAM_ENGINE_CRANKSHAFT.get(), RenderSteamEngineCrankshaft::new);
    }

    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Registry.ENTITY_BOILER_TANK.get(), (tank, direction) -> tank.getFluidHandler(direction));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Registry.ENTITY_STEAM_PIPE.get(), (tile, side) -> tile.getFluidHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Registry.ENTITY_STEAM_ENGINE.get(), (tile, side) -> tile.getFluidHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Registry.ENTITY_FLUID_FIREBOX.get(), (tile, side) -> tile.getFuelHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Registry.ENTITY_SOLID_FIREBOX.get(), (tile, side) -> tile.getFuelHandler(side));
    }

    public void onClientSetup(FMLClientSetupEvent event) {
        ItemBlockRenderTypes.setRenderLayer(Registry.STEAM_PIPE.get(), RenderType.cutout());
    }

    public void registerFluidTypes(RegisterClientExtensionsEvent event) {
        event.registerFluidType(
                new IClientFluidTypeExtensions() {
                    public int getTintColor() {
                        return 0xffffffff;
                    }

                    public ResourceLocation getStillTexture() {
                        return ResourceLocation.fromNamespaceAndPath(Main.MODID, "block/fluid/steam");
                    }

                    public ResourceLocation getFlowingTexture() {
                        return ResourceLocation.fromNamespaceAndPath(Main.MODID, "block/fluid/steam_flowing");
                    }
                }, Registry.STEAM_TYPE.get()
        );
    }

    public void addCreative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTab().equals(AgeOfSteam.Registry.AOS_CREATIVETAB.get())) {
            e.accept(Registry.BOILER_TANK.get());
            e.accept(Registry.SOLID_FIREBOX.get());
            e.accept(Registry.FLUID_FIREBOX.get());
            e.accept(Registry.ITEM_VALVE_INPUT.get());
            e.accept(Registry.ITEM_VALVE_OUTPUT.get());
            e.accept(Registry.STEAM_PIPE.get());
            e.accept(Registry.STEAM_ENGINE.get());
            e.accept(Registry.STEAM_ENGINE_CRANKSHAFT.get());
            e.accept(Registry.STEAM_ENGINE_HEAVY_BEARING.get());
        }
    }

    public void loadComplete(FMLLoadCompleteEvent event){
        ARLib.holoProjector.itemHoloProjector.registerMultiblock("Steam Engine", EntitySteamEngine.structure, EntitySteamEngine.charMapping);
    }
}