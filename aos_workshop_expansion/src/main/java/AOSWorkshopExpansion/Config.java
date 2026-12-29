package AOSWorkshopExpansion;

import ARLib.network.SimpleNetworkPacket;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config implements SimpleNetworkPacket.SimpleNetworkDataReceiver{

    public static Path CONFIG_PATH = Path.of(FMLPaths.CONFIGDIR.get().toString(), Main.MODID + ".json");
    public static String PACKET_ID = Main.MODID + "_config_sync";
    public static Config INSTANCE = loadConfig();

    public float Sieve_Base_Resistance = 5;
    public float Sieve_K = 5;
    public float Sieve_Click_Force = 50;
    public int Sieve_Inventory_Size = 3;
    public int Sieve_Inventory_Size_Hopper = 64;

    public float Millstone_Resistance = 120;
    public float Millstone_Inertia = 10;
    public float Millstone_Max_Stress = 600;

    public float SpinningWheel_Base_Resistance = 1;
    public float SpinningWheel_K = 0.5f;
    public float SpinningWheel_Click_Force = 10f;
    public float SpinningWheel_Inertia = 3f;

    public float Woodmill_Base_resistance = 10;
    public float Woodmill_Speed_Multiplier = 1;
    public float Woodmill_Inertia = 0.2f;

    public float Conveyor_Resistance = 1;
    public float Conveyor_Inertia = 0.1f;
    public float Conveyor_Max_Stress = 200;
    public float Conveyor_Engine_Resistance = 1;
    public float Conveyor_Engine_Inertia = 0.2f;
    public float Conveyor_Engine_Max_Stress = 600;

    public float Drill_Base_Resistance = 5;
    public float Drill_Mining_Resistance = 150;
    public float Drill_Inertia = 3;
    public float Drill_Max_Stress = 600;

    public float Piston_Base_Resistance = 5;
    public float Piston_Per_Block_Resistance = 5;
    public float Piston_Inertia = 0.2f;
    public float Piston_Max_Stress = 1800;

    public static Config loadConfig() {
        Config c = new Config();
        if (!Files.exists(CONFIG_PATH)) {
            try {
                System.out.println("missing config file: " + CONFIG_PATH + " - writing default");
                Files.writeString(CONFIG_PATH, new Gson().toJson(c));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        try {
            String jsonContent = Files.readString(CONFIG_PATH);
            Gson gson = new Gson();
            c = gson.fromJson(jsonContent, Config.class);
        } catch (JsonSyntaxException | IOException e) {
            throw new RuntimeException(e);
        }
        return c;
    }

    public static void SyncConfig(ServerPlayer p) {
        if (p != null) {
            PacketDistributor.sendToPlayer(p, new SimpleNetworkPacket(PACKET_ID, new Gson().toJson(INSTANCE)));
        }
    }

    public void readClient(String data) {
        INSTANCE = new Gson().fromJson(data, Config.class);
        System.out.println("client loaded aos workshop expansion config:" + data);
    }
}
