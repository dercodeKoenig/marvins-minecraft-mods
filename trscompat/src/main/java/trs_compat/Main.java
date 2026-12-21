package trs_compat;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;

@Mod(Main.MODID)
public class Main {
    public static final String MODID = "trscompat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Main(IEventBus modEventBus, ModContainer modContainer) {
        AxeShapelessCraftingRecipe.SERIALIZERS.register(modEventBus);
    }
}
