package BetterResearchStation;

import ARLib.network.SimpleNetworkPacket;
import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import BetterResearchStation.BlockEntities.EntityResearchStation;
import BetterResearchStation.RecipeManagement.CraftingRecipeManager;
import BetterResearchStation.RecipeManagement.ResearchRecipeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

import static BetterResearchStation.Registry.*;


@Mod(Main.MODID)
public class Main {

    public static final String MODID = "better_research_station";

    public Main(IEventBus modEventBus, ModContainer modContaine) {
        NeoForge.EVENT_BUS.addListener(Main::addReloadListener);
        NeoForge.EVENT_BUS.addListener(Main::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(Main::onBlockPlace);
        NeoForge.EVENT_BUS.addListener(Main::onRightClickBlock);

        if (FMLLoader.getDist().isClient()) {
            modEventBus.addListener(ClientSetup::registerEntityRenderers);
        }
        modEventBus.addListener(Main::addCreative);
        modEventBus.addListener(Main::entityAttributeCreation);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ENTITIES.register(modEventBus);
        CREATIVE_TAB.register(modEventBus);

        SimpleNetworkPacket.registerReceiver(ResearchRecipeManager.PACKET_ID, ResearchRecipeManager.INSTANCE);
        SimpleNetworkPacket.registerReceiver(CraftingRecipeManager.PACKET_ID, CraftingRecipeManager.INSTANCE);
    }

    public static void entityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ENTITY_RESEARCHER.get(), ResearcherNPC.createAttributes().build());
    }

    public static void addReloadListener(AddReloadListenerEvent e) {
        e.addListener(ResearchRecipeManager.INSTANCE);
        e.addListener(CraftingRecipeManager.INSTANCE);
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        for (ServerPlayer p : event.getRelevantPlayers().toList()) {
            CraftingRecipeManager.INSTANCE.syncRecipesToPlayer(p);
            ResearchRecipeManager.INSTANCE.syncRecipesToPlayer(p);
        }
    }

    // hammer/quill ids: resolved at use time, never at class load - registry contents (including our own
    // items) only exist after the registering mod has been constructed
    public static final ResourceLocation AOS_WOODEN_HAMMER = ResourceLocation.parse("age_of_steam:wooden_hammer");
    public static final ResourceLocation IE_HAMMER = ResourceLocation.parse("immersiveengineering:hammer");
    public static final ResourceLocation IRON_QUILL = ResourceLocation.parse("better_research_station:iron_quill");

    public static boolean isHammer(ItemStack stack) {
        return isItem(stack, AOS_WOODEN_HAMMER) || isItem(stack, IE_HAMMER);
    }

    public static boolean isQuill(ItemStack stack) {
        return isItem(stack, IRON_QUILL);
    }

    private static boolean isItem(ItemStack stack, ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.get(id);
        return item != null && stack.is(item);
    }

    // right-clicking a station with its tool advances it: hammer -> engineering, quill -> research
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof Player player) {
            ItemStack held = player.getItemInHand(event.getHand());
            BlockPos pos = event.getHitVec().getBlockPos();
            BlockState state = player.level().getBlockState(pos);
            if (isHammer(held) && state.is(ENGINEERING_STATION.get())) {
                if (player.level().getBlockEntity(pos) instanceof EntityEngineeringStation station) station.hammer(player);
                event.setCanceled(true);
            } else if (isQuill(held) && state.is(RESEARCH_STATION.get())) {
                if (player.level().getBlockEntity(pos) instanceof EntityResearchStation station) station.quillAdvance(player);
                event.setCanceled(true);
            }
        }
    }

    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (event.getPlacedBlock().is(ENGINEERING_STATION.get()))
                player.sendSystemMessage(Component.literal("Use a Hammer to advance Crafting, or hire a Researcher NPC."));
            else if (event.getPlacedBlock().is(RESEARCH_STATION.get()))
                player.sendSystemMessage(Component.literal("Use the Quill to advance Research, or hire a Researcher NPC."));
        }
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