package advRocketry.Research;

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
    public float successProb = 0.1f;
    public float durationFactor = 1;
    public int forceSuccessAfterFailedAttempts = 20;

    public Goal(String id, Item target){
        this.id = id;
        this.target = target;
    }
}
