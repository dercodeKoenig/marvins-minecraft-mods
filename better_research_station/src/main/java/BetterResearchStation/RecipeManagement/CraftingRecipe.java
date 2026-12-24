package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CraftingRecipe {
    public String id;                                           // unique id
    public RecipePart targetItem;                               // what to produce (must be unique too)
    public String dependency = null;                            // research id dependency
    public List<RecipePart> requirements = new ArrayList<>();   // crafting requirements
    public float speedFactor = 1f;                              // how fast the researcher crafts (0 - 1), smaller values will make it read & craft more before completing
    public boolean requiresResearcher = false;                  // if true, hammering wont work and npc can craft only
    public List<String> excludeFromCraftingAnimation = new ArrayList<>(); // items from requirements to exclude in npc crafting animation
    public int groupId = 0;                                     // for sorting / grouping in crafting view gui

    private transient ItemStack cachedItem;

    public ItemStack getItem() {
        // lazy fetch for item to simplify recipe sync when item is just a String
        if (cachedItem == null)
            cachedItem = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(targetItem.id)), targetItem.amount);
        return cachedItem.copy();
    }
}
