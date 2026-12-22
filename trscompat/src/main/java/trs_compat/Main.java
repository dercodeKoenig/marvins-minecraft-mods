package trs_compat;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@Mod(Main.MODID)
public class Main {
    public static final String MODID = "trscompat";

    public Main(IEventBus modEventBus, ModContainer modContainer) {
        AxeShapelessCraftingRecipe.SERIALIZERS.register(modEventBus);
        
        modEventBus.addListener(this::onAddPackFinders);
    }

    private void onAddPackFinders(AddPackFindersEvent event) {
        // Register for whichever pack type this event is for. The event fires once
        // for SERVER_DATA (recipes/tags) and once for CLIENT_RESOURCES (lang/models),
        // so this single call covers both: data overrides server-side, lang overrides
        // client-side. TOP position means our pack is applied last and always wins.
        event.addPackFinders(
                ResourceLocation.fromNamespaceAndPath(MODID, "datapack"),
                event.getPackType(),
                Component.literal("TRS Compat"),
                PackSource.DEFAULT,
                true,
                Pack.Position.TOP);
    }
}
