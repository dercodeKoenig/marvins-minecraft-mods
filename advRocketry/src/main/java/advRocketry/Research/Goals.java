package advRocketry.Research;

import advRocketry.Registry.Items;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class Goals {
    public static Map<String, Goal> entries = new LinkedHashMap<>();
    static {
        Goal rocketAssembler = new Goal("rocketAssembler", Items.ITEM_ROCKET_ASSEMBLER.get());
        rocketAssembler.craftingRequirements.add(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 3));
        rocketAssembler.craftingRequirements.add(new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 2));
        rocketAssembler.researchRequirements.add(new ItemStack(net.minecraft.world.item.Items.REDSTONE, 6));
        rocketAssembler.researchRequirements.add(new ItemStack(net.minecraft.world.item.Items.DIAMOND, 2));
        rocketAssembler.successProb = 0.2f;
        rocketAssembler.durationFactor = 0.5f;
        entries.put(rocketAssembler.id, rocketAssembler);


        Goal asteroidMiner = new Goal("asteroidMiner", Items.ITEM_LAUNCH_STATION_ASTEROID_MISSIONS.get());
        asteroidMiner.craftingRequirements.add(new ItemStack(net.minecraft.world.item.Items.IRON_BLOCK, 3));
        asteroidMiner.craftingRequirements.add(new ItemStack(net.minecraft.world.item.Items.GOLD_BLOCK, 2));
        asteroidMiner.researchRequirements.add(new ItemStack(net.minecraft.world.item.Items.REDSTONE_BLOCK, 6));
        asteroidMiner.researchRequirements.add(new ItemStack(net.minecraft.world.item.Items.DIAMOND_BLOCK, 2));
        asteroidMiner.dependencies.add(rocketAssembler.id);
        asteroidMiner.successProb = 0.1f;
        asteroidMiner.durationFactor = 0.2f;
        entries.put(asteroidMiner.id, asteroidMiner);
    }
}
