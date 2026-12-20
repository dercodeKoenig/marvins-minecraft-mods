package AOSOil;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuration for oil spring world generation.
 * <p>
 * Stored as JSON in the mod's config directory. All fields can be edited by the
 * user; the file is created with default values on first launch.
 */
public class OilConfig {

    public static OilConfig INSTANCE = loadConfig();

    /**
     * Dimension ids (e.g. "minecraft:overworld") in which oil springs may generate.
     * Empty list means no dimension is allowed (oil springs are fully disabled).
     */
    public List<String> dimensions = new ArrayList<>();

    /**
     * Biome whitelist. If empty, every biome of an allowed dimension may generate
     * oil springs (subject to the chance settings and the "land only" rule).
     * If not empty, only the listed biomes generate oil springs.
     */
    public List<String> biomes = new ArrayList<>();

    /**
     * Overall generation chance, expressed as "1 in N chunks".
     * Higher N = rarer. Used for biomes that have no entry in {@link #biomeChances}.
     */
    public int defaultChance = 64;

    /**
     * Per biome generation chances, expressed as "1 in N chunks".
     * Biomes not listed here use {@link #defaultChance}.
     * Deserts get a higher chance (smaller N) by default.
     */
    public Map<String, Integer> biomeChances = new LinkedHashMap<>();

    public OilConfig() {
        dimensions.add("minecraft:overworld");
        // empty whitelist = all biomes allowed
        // biomeChances.put("minecraft:desert", 32);
    }

    /**
     * Whether oil springs may generate in the given dimension id.
     */
    public boolean isDimensionAllowed(String dimensionId) {
        return dimensions.contains(dimensionId);
    }

    /**
     * Whether oil springs may generate in the given biome id.
     * An empty whitelist allows every biome.
     */
    public boolean isBiomeAllowed(String biomeId) {
        return biomes.isEmpty() || biomes.contains(biomeId);
    }

    /**
     * The "1 in N chunks" chance for the given biome id.
     */
    public int getChanceForBiome(String biomeId) {
        Integer chance = biomeChances.get(biomeId);
        return (chance != null && chance > 0) ? chance : Math.max(1, defaultChance);
    }

    public static OilConfig loadConfig() {
        String filename = "aos_steam_engine_oil.json";
        Path configDir = Paths.get(FMLPaths.CONFIGDIR.get().toString());
        Path filePath = configDir.resolve(filename);

        try {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();

            if (!Files.exists(filePath)) {
                Files.createDirectories(configDir);
                String json = gson.toJson(new OilConfig());
                Files.writeString(filePath, json);
                System.out.println("Created oil config file: " + filePath);
            }
            String json = Files.readString(filePath);
            OilConfig c = gson.fromJson(json, OilConfig.class);
            System.out.println("Loaded oil config file: " + filePath);
            return c;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}