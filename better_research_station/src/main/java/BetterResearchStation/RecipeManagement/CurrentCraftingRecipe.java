package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;
import BetterResearchStation.ResearcherNPC;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CurrentCraftingRecipe {

    public String id = ""; // research id
    public int progress; // progress advanced on hammering
    public ResearcherNPC.Action currentAction = ResearcherNPC.Action.COLLECT_MATERIALS;

    public CurrentCraftingRecipe() {
        this("");
    }

    public CurrentCraftingRecipe(String id) {
        this.id = id;
        this.progress = 0;
    }

    public static CurrentCraftingRecipe load(HolderLookup.Provider registryAccess, CompoundTag tag) {
        CurrentCraftingRecipe c = new CurrentCraftingRecipe();
        c.id = tag.getString("id");
        c.currentAction = ResearcherNPC.Action.values()[tag.getInt("currentAction")];
        c.progress = tag.getInt("progress");
        return c;
    }

    public int progressPercent() {
        return progress * 100 / CraftingRecipeManager.get(id).stepsRequired;
    }

    public CompoundTag save(HolderLookup.Provider registryAccess) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putInt("currentAction", currentAction.ordinal());
        tag.putInt("progress", progress);
        return tag;
    }
}
