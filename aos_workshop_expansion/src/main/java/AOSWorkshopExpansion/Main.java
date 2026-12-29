package AOSWorkshopExpansion;


import AOSWorkshopExpansion.Conveyor.RenderConveyorBelt;
import AOSWorkshopExpansion.Drill.RenderDrill;
import AOSWorkshopExpansion.MillStone.MillstoneRecipeManager;
import AOSWorkshopExpansion.Piston.RenderPiston;
import AOSWorkshopExpansion.Sieve.SieveRecipeManager;
import AOSWorkshopExpansion.SpinningWheel.SpinningWheelRecipeManager;
import AOSWorkshopExpansion.WoodMill.WoodMillRecipeManager;
import ARLib.holoProjector.itemHoloProjector;
import AOSWorkshopExpansion.MillStone.EntityMillStone;
import AOSWorkshopExpansion.MillStone.RenderMillStone;
import AOSWorkshopExpansion.Sieve.RenderSieve;
import AOSWorkshopExpansion.SpinningWheel.RenderSpinningWheel;
import AOSWorkshopExpansion.WoodMill.EntityWoodMill;
import AOSWorkshopExpansion.WoodMill.RenderWoodMill;
import ARLib.network.SimpleNetworkPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.io.IOException;

import static AOSWorkshopExpansion.Registry.*;
import static AgeOfSteam.Registry.AOS_CREATIVETAB;


@Mod(Main.MODID)
public class Main {

    public static final String MODID = "aos_workshop_expansion";

    public Main(IEventBus modEventBus, ModContainer modContaine) throws IOException {
        //modEventBus.register(this);
        NeoForge.EVENT_BUS.addListener(Main::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(Main::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(Main::addReloadListener);

        modEventBus.addListener(Main::addCreative);
        modEventBus.addListener(Main::loadComplete);
        modEventBus.addListener(Main::registerEntityRenderers);
        modEventBus.addListener(Main::registerCapabilities);
        Registry.register(modEventBus);


        SimpleNetworkPacket.registerReceiver(Config.PACKET_ID, Config.INSTANCE);
        SimpleNetworkPacket.registerReceiver(WoodMillRecipeManager.PACKET_ID, WoodMillRecipeManager.INSTANCE);
        SimpleNetworkPacket.registerReceiver(MillstoneRecipeManager.PACKET_ID, MillstoneRecipeManager.INSTANCE);
        SimpleNetworkPacket.registerReceiver(SpinningWheelRecipeManager.PACKET_ID, SpinningWheelRecipeManager.INSTANCE);
        SimpleNetworkPacket.registerReceiver(SieveRecipeManager.PACKET_ID, SieveRecipeManager.INSTANCE);
    }

    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent login) {
        if (login.getEntity() instanceof ServerPlayer p) {
            Config.SyncConfig(p);
        }
    }

    public static void addReloadListener(AddReloadListenerEvent e) {
        e.addListener(WoodMillRecipeManager.INSTANCE);
        e.addListener(MillstoneRecipeManager.INSTANCE);
        e.addListener(SieveRecipeManager.INSTANCE);
        e.addListener(SpinningWheelRecipeManager.INSTANCE);
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        for (ServerPlayer p : event.getRelevantPlayers().toList()) {
            WoodMillRecipeManager.syncRecipes(p);
            MillstoneRecipeManager.syncRecipes(p);
            SieveRecipeManager.syncRecipes(p);
            SpinningWheelRecipeManager.syncRecipes(p);
        }
    }

    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ENTITY_SIEVE.get(), RenderSieve::new);
        event.registerBlockEntityRenderer(ENTITY_WOODMILL.get(), RenderWoodMill::new);
        event.registerBlockEntityRenderer(ENTITY_SPINNING_WHEEL.get(), RenderSpinningWheel::new);
        event.registerBlockEntityRenderer(ENTITY_MILLSTONE.get(), RenderMillStone::new);
        event.registerBlockEntityRenderer(ENTITY_CONVEYOR_BELT.get(), RenderConveyorBelt::new);
        event.registerBlockEntityRenderer(ENTITY_PISTON.get(), RenderPiston::new);
        event.registerBlockEntityRenderer(ENTITY_DRILL.get(), RenderDrill::new);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY_CONVEYOR_BELT.get(), (x, y) -> (x));
    }

    public static void addCreative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTab().equals(AOS_CREATIVETAB.get())) {
            e.accept(SIEVE.get());
            e.accept(STRING_MESH.get());
            e.accept(IRON_MESH.get());
            e.accept(SIEVE_HOPPER_UPGRADE.get());

            e.accept(SPINNING_WHEEL.get());

            e.accept(WOODMILL.get());

            e.accept(MILLSTONE.get());
            e.accept(FLOUR.get());

            e.accept(CONVEYOR_BELT.get());
            e.accept(CONVEYOR_ENGINE.get());

            e.accept(PISTON.get());
            e.accept(PISTON_HEAD.get());
            e.accept(PISTON_EXTENSION.get());

            e.accept(DRILL.get());
        }
    }

    public static void loadComplete(FMLLoadCompleteEvent e) {
        itemHoloProjector.registerMultiblock("MillStone", EntityMillStone.structure, EntityMillStone.charMapping);
        itemHoloProjector.registerMultiblock("WoodMill", EntityWoodMill.structure, EntityWoodMill.charMapping);
    }
}