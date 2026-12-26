package AgeOfSteam;

import ARLib.network.SimpleNetworkPacket;
import AgeOfSteam.Blocks.Mechanics.Axle.RenderReinforcedAxle;
import AgeOfSteam.Blocks.Mechanics.Axle.RenderWoodenAxle;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.RenderBigWoodenCrankShaft;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.RenderSmallWoodenCrankShaft;
import AgeOfSteam.Blocks.Mechanics.DistributorGearbox.RenderReinforcedDistributorGearbox;
import AgeOfSteam.Blocks.Mechanics.DistributorGearbox.RenderWoodenDistributorGearbox;
import AgeOfSteam.Blocks.Mechanics.FlyWheel.RenderReinforcedFlyWheelLarge;
import AgeOfSteam.Blocks.Mechanics.FlyWheel.RenderWoodenFlyWheel;
import AgeOfSteam.Blocks.Mechanics.BlockMotor.RenderMotor;
import AgeOfSteam.Blocks.Mechanics.FlyWheel.RenderWoodenFlyWheelLarge;
import AgeOfSteam.Blocks.Mechanics.Gearbox.RenderReinforcedGearbox;
import AgeOfSteam.Blocks.Mechanics.Gearbox.RenderWoodenGearbox;
import AgeOfSteam.Blocks.Mechanics.HandGenerator.RenderHandGenerator;

import AgeOfSteam.Blocks.Mechanics.TJunction.RenderReinforcedTJunction;
import AgeOfSteam.Blocks.Mechanics.TJunction.RenderWoodenTJunction;
import AgeOfSteam.Config.Config;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static AgeOfSteam.Registry.*;


@Mod(Main.MODID)
public class Main {

    public static final String MODID = "age_of_steam";

    public Main(IEventBus modEventBus, ModContainer modContaine) {
        //modEventBus.register(this);

        NeoForge.EVENT_BUS.addListener(this::onPlayerLogin);

        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(this::RegisterCapabilities);
        modEventBus.addListener(this::registerEntityRenderers);
        Registry.register(modEventBus);

        SimpleNetworkPacket.registerReceiver("aos_config_sync", Config.INSTANCE);

    }

    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent login) {
        if (login.getEntity() instanceof ServerPlayer p) {
            Config.INSTANCE.SyncConfig(p);
        }
    }

    public void onClientSetup(FMLClientSetupEvent event) {
        ItemBlockRenderTypes.setRenderLayer(WOODEN_DISTRIBUTOR_GEARBOX.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(REINFORCED_DISTRIBUTOR_GEARBOX.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(WOODEN_GEARBOX.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(REINFORCED_GEARBOX.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(WOODEN_TJUNCTION.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(REINFORCED_TJUNCTION.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(WOODEN_AXLE_ENCASED.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(REINFORCED_AXLE_ENCASED.get(), RenderType.cutout());
    }


    public void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ENTITY_WOODEN_AXLE.get(), RenderWoodenAxle::new);
        event.registerBlockEntityRenderer(ENTITY_REINFORCED_AXLE.get(), RenderReinforcedAxle::new);
        event.registerBlockEntityRenderer(ENTITY_WOODEN_AXLE_ENCASED.get(), RenderWoodenAxle::new);
        event.registerBlockEntityRenderer(ENTITY_REINFORCED_AXLE_ENCASED.get(), RenderReinforcedAxle::new);

        event.registerBlockEntityRenderer(ENTITY_WOODEN_FLYWHEEL.get(), RenderWoodenFlyWheel::new);
        event.registerBlockEntityRenderer(ENTITY_WOODEN_FLYWHEEL_LARGE.get(), RenderWoodenFlyWheelLarge::new);
        event.registerBlockEntityRenderer(ENTITY_REINFORCED_FLYWHEEL_LARGE.get(), RenderReinforcedFlyWheelLarge::new);

        event.registerBlockEntityRenderer(ENTITY_SMALL_WOODEN_CRANKSHAFT.get(), RenderSmallWoodenCrankShaft::new);
        event.registerBlockEntityRenderer(ENTITY_BIG_WOODEN_CRANKSHAFT.get(), RenderBigWoodenCrankShaft::new);

        event.registerBlockEntityRenderer(ENTITY_WOODEN_DISTRIBUTOR_GEARBOX.get(), RenderWoodenDistributorGearbox::new);
        event.registerBlockEntityRenderer(ENTITY_REINFORCED_DISTRIBUTOR_GEARBOX.get(), RenderReinforcedDistributorGearbox::new);
        event.registerBlockEntityRenderer(ENTITY_WOODEN_GEARBOX.get(), RenderWoodenGearbox::new);
        event.registerBlockEntityRenderer(ENTITY_REINFORCED_GEARBOX.get(), RenderReinforcedGearbox::new);
        event.registerBlockEntityRenderer(ENTITY_WOODEN_TJUNCTION.get(), RenderWoodenTJunction::new);
        event.registerBlockEntityRenderer(ENTITY_REINFORCED_TJUNCTION.get(), RenderReinforcedTJunction::new);

        event.registerBlockEntityRenderer(ENTITY_MOTOR.get(), RenderMotor::new);
        event.registerBlockEntityRenderer(ENTITY_HAND_GENERATOR.get(), RenderHandGenerator::new);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTab().equals(AOS_CREATIVETAB.get())) {
            e.accept(WOODEN_AXLE.get());
            e.accept(REINFORCED_AXLE.get());
            e.accept(WOODEN_AXLE_ENCASED.get());
            e.accept(REINFORCED_AXLE_ENCASED.get());

            e.accept(WOODEN_FLYWHEEL.get());
            e.accept(WOODEN_FLYWHEEL_LARGE.get());
            e.accept(REINFORCED_FLYWHEEL_LARGE.get());

            e.accept(SMALL_WOODEN_CRANKSHAFT.get());
            e.accept(BIG_WOODEN_CRANKSHAFT.get());

            e.accept(WOODEN_DISTRIBUTOR_GEARBOX.get());
            e.accept(REINFORCED_DISTRIBUTOR_GEARBOX.get());

            e.accept(WOODEN_GEARBOX.get());
            e.accept(REINFORCED_GEARBOX.get());

            e.accept(WOODEN_TJUNCTION.get());
            e.accept(REINFORCED_TJUNCTION.get());

            e.accept(MOTOR.get());

            e.accept(CLUTCH.get());

            e.accept(HAND_GENERATOR.get());

            e.accept(CASING.get());
            e.accept(CASING_SLAB.get());
            e.accept(ITEM_WOODEN_HAMMER.get());
            e.accept(ITEM_STONE_HAMMER.get());
            e.accept(ITEM_IRON_HAMMER.get());
            e.accept(ITEM_DIAMOND_HAMMER.get());
            e.accept(ITEM_WOODEN_GEAR.get());
            e.accept(ITEM_IRON_GEAR.get());
            e.accept(ITEM_STEEL_GEAR.get());
        }
    }

    private void RegisterCapabilities(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ENTITY_MOTOR.get(), (x, y) -> (x.energyStorage));
    }
}