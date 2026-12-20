package BetterResearchStation;

import BetterResearchStation.Render.NPCRenderer;
import net.neoforged.neoforge.client.event.*;

import static BetterResearchStation.Registry.ENTITY_RESEARCHER;

public class ClientSetup {
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ENTITY_RESEARCHER.get(), NPCRenderer::new);
    }
}
