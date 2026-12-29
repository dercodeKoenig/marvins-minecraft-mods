package BetterResearchStation;

import ARLib.network.SimpleNetworkPacket;
import BetterResearchStation.RecipeManagement.CraftingRecipeManager;
import BetterResearchStation.RecipeManagement.ResearchRecipeManager;
import BetterResearchStation.Render.NPCRenderer;
import BetterResearchStation.Render.RenderEngineeringStation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLLoader;
import BetterResearchStation.BlockEntities.EntityResearchStation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

import static BetterResearchStation.Registry.*;


@Mod(Main.MODID)
public class Main {

    public static final String MODID = "better_research_station";

    public Main(IEventBus modEventBus, ModContainer modContaine) {
        NeoForge.EVENT_BUS.addListener(Main::addReloadListener);
        NeoForge.EVENT_BUS.addListener(Main::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(Main::onAdvancementEarn);
        NeoForge.EVENT_BUS.addListener(Main::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(BrsCommands::onRegisterCommands);

        if (FMLLoader.getDist().isClient()) {
            modEventBus.addListener(Main::registerEntityRenderers);
        }
        modEventBus.addListener(Main::addCreative);
        modEventBus.addListener(Main::entityAttributeCreation);
        modEventBus.addListener(Main::registerCapabilities);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ENTITIES.register(modEventBus);
        CREATIVE_TAB.register(modEventBus);

        SimpleNetworkPacket.registerReceiver(ResearchRecipeManager.PACKET_ID, ResearchRecipeManager.INSTANCE);
        SimpleNetworkPacket.registerReceiver(CraftingRecipeManager.PACKET_ID, CraftingRecipeManager.INSTANCE);
        SimpleNetworkPacket.registerReceiver(EntityResearchStation.ADVANCEMENT_SYNC_PACKET_ID, EntityResearchStation.ADVANCEMENT_RECEIVER);
    }

    public static void entityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ENTITY_RESEARCHER.get(), ResearcherNPC.createAttributes().build());
    }

    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ENTITY_RESEARCHER.get(), NPCRenderer::new);
        event.registerBlockEntityRenderer(ENTITY_ENGINEERING_STATION.get(), RenderEngineeringStation::new);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY_RESEARCH_STATION.get(), (be, side) -> be.inventory);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY_ENGINEERING_STATION.get(), (be, side) -> be.inventory);
    }

    public static void addReloadListener(AddReloadListenerEvent e) {
        e.addListener(ResearchRecipeManager.INSTANCE);
        e.addListener(CraftingRecipeManager.INSTANCE);
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        for (ServerPlayer p : event.getRelevantPlayers().toList()) {
            CraftingRecipeManager.INSTANCE.syncRecipesToPlayer(p);
            ResearchRecipeManager.INSTANCE.syncRecipesToPlayer(p);
            EntityResearchStation.pushAdvancementStatus(p);
        }
    }

    public static void onAdvancementEarn(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) EntityResearchStation.pushAdvancementStatus(sp);
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) EntityResearchStation.pushAdvancementStatus(sp);
    }

    public static void addCreative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTab().equals(MY_CREATIVETAB.get())) {
            e.accept(RESEARCH_STATION.get());
            e.accept(ENGINEERING_STATION.get());
            e.accept(ITEM_RESEARCH_BOOK.get());
            e.accept(ITEM_SPAWN_RESEARCHER.get());
            e.accept(ITEM_IRON_QUILL.get());
        }
    }
}