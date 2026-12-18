package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CraftingRecipe {
    public String id;
    public String targetItemId;
    public String dependency = null;
    public List<RecipePart> requirements = new ArrayList<>();
    public List<String> excludeFromCraftingAnimation = new ArrayList<>();
    public float speedFactor = 0.3f;

    private transient Item cachedItem;

    public CraftingRecipe() {
    }

    public Item getItem() {
        // lazy fetch for item to simplify recipe sync when item is just a String
        if (cachedItem == null)
            cachedItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(targetItemId));
        return cachedItem;
    }
}
