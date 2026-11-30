package advRocketry;

import advRocketry.BlockEntityRenderers.RenderObservatory;
import advRocketry.BlockEntityRenderers.RenderPressureTank;
import advRocketry.BlockEntityRenderers.RenderRocketAssembler;
import advRocketry.Registry.BlockEntities;
import advRocketry.Registry.GeneralRegistry;
import advRocketry.Render.Particles.RocketCloudParticle;
import advRocketry.Render.Particles.RocketFlameParticle;
import advRocketry.Render.Particles.RocketSmokeNoPhysicsParticle;
import advRocketry.Render.Particles.RocketSmokeParticle;
import advRocketry.Render.Static;
import advRocketry.Render.Npc.NPCRenderer;
import advRocketry.Rocket.RendererRocket;
import advRocketry.SpaceSuit.BackpackLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.io.IOException;

public class ClientSetup {

    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GeneralRegistry.ENTITY_ROCKET.get(), RendererRocket::new);
        event.registerBlockEntityRenderer(BlockEntities.ENTITY_ROCKET_ASSEMBLER.get(), RenderRocketAssembler::new);
        event.registerBlockEntityRenderer(BlockEntities.ENTITY_SPACE_STATION_ASSEMBLER.get(), RenderRocketAssembler::new);
        event.registerBlockEntityRenderer(BlockEntities.ENTITY_OBSERVATORY.get(), RenderObservatory::new);
        event.registerBlockEntityRenderer(BlockEntities.ENTITY_PRESSURE_TANK.get(), RenderPressureTank::new);
        event.registerEntityRenderer(GeneralRegistry.ENTITY_RESEARCHER.get(), NPCRenderer::new);

    }

    public static void registerShaders(RegisterShadersEvent event) {
        try {
            Static.warpTravelShader = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "warp_travel_shader"), Static.POSITION);
            event.registerShader(Static.warpTravelShader, x -> {});

            Static.localAtmosphereShader = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "atmosphere_shader"), Static.POSITION);
            event.registerShader(Static.localAtmosphereShader, x -> {});

            Static.planetShader = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "planet_shader"), Static.POSITION_TEXTURE_NORMAL);
            event.registerShader(Static.planetShader, x -> {});

            Static.planetAtmShader = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "planet_atm_shader"), Static.POSITION_TEXTURE_NORMAL);
            event.registerShader(Static.planetAtmShader, x -> {});

            Static.blitPostProcessingShader = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "blit_post_processing"), Static.POSITION);
            event.registerShader(Static.blitPostProcessingShader, x -> {});

            Static.blitShader = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "blit"), Static.POSITION);
            event.registerShader(Static.blitShader, x -> {});

            Static.blitExtractBright = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "blit_extract_bright"), Static.POSITION);
            event.registerShader(Static.blitExtractBright, x -> {});

            Static.blitBlur = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "blit_blur"), Static.POSITION);
            event.registerShader(Static.blitBlur, x -> {});

            Static.starBackgroundShader = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "star_background_shader"), Static.STAR_BACKGROUND);
            event.registerShader(Static.starBackgroundShader, x -> {});

            Static.ringSystemShader = new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Main.MODID, "ring_system_shader"), Static.POSITION_NORMAL);
            event.registerShader(Static.ringSystemShader, x -> {});

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.ROCKET_FUEL.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.OXYGEN.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.HYDROGEN.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.NITROGEN.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.METHANE.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.CO2.get(), RenderType.translucent());

        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.ROCKET_FUEL_FLOWING.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.OXYGEN_FLOWING.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.HYDROGEN_FLOWING.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.NITROGEN_FLOWING.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.METHANE_FLOWING.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.CO2_FLOWING.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.ENRICHED_LAVA.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Fluids.ENRICHED_LAVA_FLOWING.get(), RenderType.translucent());

        // Crystal blocks use translucent render for colored glass effect
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Blocks.CRYSTAL_RED.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Blocks.CRYSTAL_ORANGE.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Blocks.CRYSTAL_YELLOW.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Blocks.CRYSTAL_GREEN.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Blocks.CRYSTAL_BLUE.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(advRocketry.Registry.Blocks.CRYSTAL_PURPLE.get(), RenderType.translucent());
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(GeneralRegistry.ROCKET_SMOKE.get(), RocketSmokeParticle.Provider::new);
        event.registerSpriteSet(GeneralRegistry.ROCKET_CLOUD.get(), RocketCloudParticle.Provider::new);
        event.registerSpriteSet(GeneralRegistry.ROCKET_FLAME.get(), RocketFlameParticle.Provider::new);
        event.registerSpriteSet(GeneralRegistry.ROCKET_SMOKE_NO_PHYSICS.get(), RocketSmokeNoPhysicsParticle.Provider::new);
    }

    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        advRocketry.Registry.Fluids.registerFluidTypes(event);
    }

    public static void addArmorLayers(EntityRenderersEvent.AddLayers event) {
        // Add to all player skins (default and slim)
        for (PlayerSkin.Model skinType : event.getSkins()) {
            LivingEntityRenderer<Player, PlayerModel<Player>> renderer = event.getSkin(skinType);
            if (renderer != null) {
                renderer.addLayer( new BackpackLayer<>(renderer));
            }
        }
    }

}
