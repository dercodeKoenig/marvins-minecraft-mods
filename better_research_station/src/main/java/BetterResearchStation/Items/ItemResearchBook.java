package BetterResearchStation.Items;

import BetterResearchStation.RecipeManagement.CraftingRecipeManager;
import BetterResearchStation.RecipeManagement.CurrentResearchRecipe;
import BetterResearchStation.RecipeManagement.ResearchRecipeManager;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

import static BetterResearchStation.Registry.ITEM_RESEARCH_BOOK;

public class ItemResearchBook extends Item {
    public ItemResearchBook() {
        super(new Properties().stacksTo(1));
    }

    public static CompoundTag getStacktagOrEmpty(ItemStack stack) {
        if (stack.has(DataComponents.CUSTOM_DATA))
            return stack.get(DataComponents.CUSTOM_DATA).copyTag();
        return new CompoundTag();
    }

    public static void setTag(ItemStack stack, CompoundTag tag) {
        if (tag == null)
            stack.set(DataComponents.CUSTOM_DATA, null);
        else
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static boolean hasDependenciesFilledForResearch(String id, ItemStack stack) {
        List<String> dependencies = ResearchRecipeManager.get(id).dependencies;
        for (String i : dependencies) {
            if (!isResearchComplete(i, stack))
                return false;
        }
        return true;
    }

    public static boolean hasDependenciesFilledForViewing(String id, ItemStack stack) {
        List<String> dependencies = ResearchRecipeManager.get(id).dependencies;
        if (dependencies.isEmpty()) return true;
        for (String i : dependencies) {
            if (hasDependenciesFilledForResearch(i, stack))
                return true;
        }
        return false;
    }

    public static boolean isUnlockedForCrafting(String id, ItemStack stack) {
        String dependency = CraftingRecipeManager.get(id).dependency;
        if (dependency != null && !isResearchComplete(dependency, stack))
            return false;
        return true;
    }

    public static boolean isResearchComplete(String id, ItemStack stack) {
        if (stack.getItem().equals(ITEM_RESEARCH_BOOK.get())) {
            CompoundTag stackTag = getStacktagOrEmpty(stack);
            return stackTag.contains(id) && stackTag.getBoolean(id);
        }
        return false;
    }

    public static void setResearchComplete(String id, ItemStack stack) {
        if (stack.getItem().equals(ITEM_RESEARCH_BOOK.get())) {
            CompoundTag stackTag = getStacktagOrEmpty(stack);
            stackTag.putBoolean(id, true);
            stackTag.remove(getCRKey(id));
            setTag(stack, stackTag);
        }
    }

    public static CurrentResearchRecipe getSavedCurrentRecipeFor(String id, ItemStack stack, HolderLookup.Provider lookup) {
        if (stack.getItem().equals(ITEM_RESEARCH_BOOK.get())) {
            CompoundTag stackTag = getStacktagOrEmpty(stack);
            if (stackTag.contains(getCRKey(id))) {
                return CurrentResearchRecipe.load(lookup, stackTag.getCompound(getCRKey(id)));
            }
        }
        return null;
    }

    public static void saveCurrentRecipe(CurrentResearchRecipe r, ItemStack stack, HolderLookup.Provider lookup) {
        if (stack.getItem().equals(ITEM_RESEARCH_BOOK.get())) {
            CompoundTag stackTag = getStacktagOrEmpty(stack);
            stackTag.put(getCRKey(r.id), r.save(lookup));
            setTag(stack, stackTag);
        }
    }

    static String getCRKey(String id) {
        return "cr_" + id;
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        int completed = 0;
        for (String id : ResearchRecipeManager.all()) {
            if (isResearchComplete(id, stack)) completed++;
        }
        tooltipComponents.add(Component.literal(
                "Completed Researches: " + completed
        ));
    }
}
