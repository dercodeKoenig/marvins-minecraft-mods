package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CraftingRecipe {
    public String id;
    public Item target;
    public String dependency = null;
    public List<RecipePart> requirements = new ArrayList<>();
    public List<String> excludeFromCraftingAnimation = new ArrayList<>();
    public float speedFactor = 0.3f;
    public CraftingRecipe(){}
}
