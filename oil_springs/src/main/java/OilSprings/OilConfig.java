package OilSprings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class OilConfig {

    public static OilConfig INSTANCE = loadConfig();

    // allowed dimensions
    public List<String> dimensions = new ArrayList<>();

    // allowed biomes (if empty, all are allowed)
    public List<String> biomes = new ArrayList<>();

    // 1 in x chunks
    public int defaultChance = 512;
    public Map<String, Integer> biomeChances = new LinkedHashMap<>();

    public OilConfig() {
        dimensions.add("minecraft:overworld");
        biomeChances.put(Biomes.DESERT.location().toString(), defaultChance / 4);
        biomeChances.put(Biomes.BADLANDS.location().toString(), defaultChance / 4);
        biomeChances.put(Biomes.ERODED_BADLANDS.location().toString(), defaultChance / 4);
    }

    public boolean isDimensionAllowed(String dimensionId) {
        return dimensions.contains(dimensionId);
    }

    public boolean isBiomeAllowed(String biomeId) {
        return biomes.isEmpty() || biomes.contains(biomeId);
    }

    public int getChanceForBiome(String biomeId) {
        Integer chance = biomeChances.get(biomeId);
        return (chance != null && chance > 0) ? chance : Math.max(1, defaultChance);
    }

    public static OilConfig loadConfig() {
        String filename = "oil_springs.json";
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