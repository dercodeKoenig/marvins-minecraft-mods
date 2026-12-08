package AOSSteamEngine;


import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import java.io.IOException;

@Mod(Main.MODID)
public class Main {

    public static final String MODID = "aos_steam_engine";

    public Main(IEventBus modEventBus, ModContainer modContaine) throws IOException {
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerCapabilities);

        Registry.BLOCKS.register(modEventBus);
        Registry.ITEMS.register(modEventBus);
        Registry.BLOCK_ENTITIES.register(modEventBus);
    }

    public void registerCapabilities(RegisterCapabilitiesEvent event) {

    }

    public void addCreative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTab().equals(AgeOfSteam.Registry.AOS_CREATIVETAB.get())) {
            e.accept(Registry.BOILER_TANK.get());
            e.accept(Registry.SOLID_FIREBOX.get());
        }
    }
}