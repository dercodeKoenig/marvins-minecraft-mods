package AOSFluidPump;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Config {
    public static Config INSTANCE = loadConfig();

    public boolean consumeWater = true;
    public int maxRadius = 96;
    public int scanPerTick = 1000;
    public int tankCapacity = 10000;
    public double resistance = 100;

    public static Config loadConfig() {
        String filename = "mechanical_pump.json";
        Path configDir = Paths.get(FMLPaths.CONFIGDIR.get().toString());
        Path filePath = configDir.resolve(filename);

        try {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            if (!Files.exists(filePath)) {
                Files.createFile(filePath);
                Files.writeString(filePath, gson.toJson(new Config()));
                System.out.println("Created Mechanical Pump config file: " + filePath);
            }
            String json = Files.readString(filePath);
            Config c = gson.fromJson(json, Config.class);
            System.out.println("Loaded Mechanical Pump config file: " + filePath);
            return c;

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
