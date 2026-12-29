package OilSprings;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Main.MODID)
public class Main {

    public static final String MODID = "oil_springs";

    public Main(IEventBus modEventBus) {
        Registry.BLOCKS.register(modEventBus);
        Registry.FEATURES.register(modEventBus);
    }
}