package AOSQuarry;


import AOSQuarry.Render.RenderLandmark;
import AOSQuarry.Render.RenderQuarry;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import java.io.IOException;

import static AOSQuarry.Registry.ENTITY_LANDMARK;
import static AOSQuarry.Registry.ENTITY_QUARRY;

@Mod(Main.MODID)
public class Main {

    public static final String MODID = "aos_quarry";

    public Main(IEventBus modEventBus, ModContainer modContaine) throws IOException {
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerEntityRenderers);
        modEventBus.addListener(this::registerCapabilities);

        Registry.BLOCKS.register(modEventBus);
        Registry.ITEMS.register(modEventBus);
        Registry.BLOCK_ENTITIES.register(modEventBus);
    }

    public void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ENTITY_QUARRY.get(), RenderQuarry::new);
        event.registerBlockEntityRenderer(ENTITY_LANDMARK.get(), RenderLandmark::new);
    }

    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY_QUARRY.get(), (quarry, direction) -> {
            if (direction == quarry.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                return quarry.inventory;
            }
            return null;
        });
    }

    public void addCreative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTab().equals(AgeOfSteam.Registry.AOS_CREATIVETAB.get())) {
            //e.accept(Registry.STRUCTURE.get());
            e.accept(Registry.QUARRY.get());
            e.accept(Registry.LANDMARK.get());
            e.accept(Registry.ITEM_IRON_TOOL_UPGRADE.get());
            e.accept(Registry.ITEM_DIAMOND_TOOL_UPGRADE.get());
            e.accept(Registry.ITEM_CAPACITY_UPGRADE.get());
            e.accept(Registry.ITEM_DEPTH_UPGRADE.get());
        }
    }
}