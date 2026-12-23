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
    public RecipePart targetItem;
    public String dependency = null;
    public List<RecipePart> requirements = new ArrayList<>();
    public float speedFactor = 0.3f;
    public boolean requiresResearcher = false;
    public List<String> excludeFromCraftingAnimation = new ArrayList<>();

    private transient ItemStack cachedItem;

    public ItemStack getItem() {
        // lazy fetch for item to simplify recipe sync when item is just a String
        if (cachedItem == null)
            cachedItem = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(targetItem.id)), targetItem.amount);
        return cachedItem.copy();
    }
}
