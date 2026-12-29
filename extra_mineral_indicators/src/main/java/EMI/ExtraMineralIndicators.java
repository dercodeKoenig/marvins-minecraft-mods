package EMI;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(ExtraMineralIndicators.MODID)
public class ExtraMineralIndicators {
	public static final String MODID = "extra_mineral_indicators";
	public static final Logger LOGGER = LogUtils.getLogger();

	private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(BuiltInRegistries.FEATURE, MODID);

	static {
		FEATURES.register("surface_deposit", SurfaceDepositFeature::new);
	}

	public ExtraMineralIndicators(IEventBus modBus) {
		FEATURES.register(modBus);
	}
}