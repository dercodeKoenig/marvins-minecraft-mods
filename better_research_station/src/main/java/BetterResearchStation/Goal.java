package BetterResearchStation;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class Goal {
    public String id;
    public Item target;
    public List<String> dependencies = new ArrayList<>();
    public List<ItemStack> researchRequirements = new ArrayList<>();
    public List<ItemStack> craftingRequirements = new ArrayList<>();
    public float successProb = 0.1f; // after a full research run, this is chance of completing the research
    public float durationFactor = 0.3f; // chance to choose action that advanced progress vs doing random shit
    public int forceSuccessAfterFailedAttempts = 20; // after so many failed attempts, next attempt will succeed 100%

    public Goal(String id, Item target){
        this.id = id;
        this.target = target;
    }
}
