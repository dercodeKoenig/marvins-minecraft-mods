package BetterResearchStation.RecipeManagement;

import ARLib.utils.RecipePart;
import BetterResearchStation.ResearcherNPC;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class CurrentRecipe {

    public String id = ""; // research id
    public List<RecipePart> inputChain = new ArrayList<>(); // generate a chain of remaining inputs to consume in specific order
    public ResearcherNPC.Action currentAction = ResearcherNPC.Action.COLLECT_MATERIALS;
    public List<ItemStack> collectedItems = new ArrayList<>(); // what was already collected

    public CurrentRecipe() {
        this("");
    }

    public CurrentRecipe(String id) {
        this.id = id;
    }

    public static CurrentRecipe load(HolderLookup.Provider registryAccess, CompoundTag tag) {
        CurrentRecipe c = new CurrentRecipe();
        c.id = tag.getString("id");
        c.currentAction = ResearcherNPC.Action.values()[tag.getInt("currentAction")];
        c.inputChain.clear();
        ListTag inputChainTag = tag.getList("inputChain", Tag.TAG_COMPOUND);
        for (int i = 0; i < inputChainTag.size(); i++) {
            CompoundTag t = inputChainTag.getCompound(i);
            RecipePart p = new RecipePart();
            p.id = t.getString("id");
            p.amount = t.getInt("amount");
            c.inputChain.add(p);
        }
        ListTag collectedItemsTag = tag.getList("collectedItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < collectedItemsTag.size(); i++) {
            CompoundTag t = collectedItemsTag.getCompound(i);
            ItemStack stack = ItemStack.parse(registryAccess, t.get("itemTag")).get();
            stack.setCount(t.getInt("count"));
            c.collectedItems.add(stack);
        }
        return c;
    }

    public void restartForResearch() {
        generateRandomInputChain(ResearchRecipeManager.get(id).requirements);
        currentAction = ResearcherNPC.Action.COLLECT_MATERIALS;
    }

    public void restartForCrafting() {
        copyInputChain(CraftingRecipeManager.get(id).requirements);
        currentAction = CraftingRecipeManager.get(id).speedFactor < 0.8 ? ResearcherNPC.Action.READ_BOOK : ResearcherNPC.Action.COLLECT_MATERIALS;
    }

    public void addCollectedItem(ItemStack collected) {
        for (ItemStack i : collectedItems) {
            if (ItemStack.isSameItemSameComponents(collected, i)) {
                i.grow(collected.getCount());
                return;
            }
        }
        collectedItems.add(collected);
    }

    public void copyInputChain(List<RecipePart> requirements) {
        this.inputChain.clear();
        for (RecipePart req : requirements) {
            if (req.amount > 0) {
                inputChain.add(new RecipePart(req.id, req.amount));
            }
        }
    }

    public void generateRandomInputChain(List<RecipePart> requirements) {
        this.inputChain.clear();

        List<RecipePart> pool = new ArrayList<>();
        int totalRemaining = 0;

        for (RecipePart req : requirements) {
            if (req.amount > 0) {
                RecipePart copy = new RecipePart(req.id, req.amount);
                pool.add(copy);
                totalRemaining += copy.amount;
            }
        }

        while (totalRemaining > 0) {
            int roll = new Random().nextInt(totalRemaining);
            int cumulative = 0;
            RecipePart chosenPoolStack = null;

            for (RecipePart entry : pool) {
                if (entry.amount <= 0) continue;
                cumulative += entry.amount;
                if (roll < cumulative) {
                    chosenPoolStack = entry;
                    break;
                }
            }

            if (chosenPoolStack == null) {
                break;
            }

            int baseAmount = 0;
            for (RecipePart req : requirements) {
                if (req.id.equals(chosenPoolStack.id)) {
                    baseAmount = req.amount;
                }
            }

            int chunkSize = new Random().nextInt(
                    Math.max(1, (int) (baseAmount * ResearchRecipeManager.get(id).speedFactor * requirements.size()))
            ) + 1;
            chunkSize = Math.min(chosenPoolStack.amount, chunkSize);

            inputChain.add(new RecipePart(chosenPoolStack.id, chunkSize));
            chosenPoolStack.amount -= chunkSize;
            totalRemaining -= chunkSize;
        }
    }

    public int progressPercent() {
        int missing = 0;
        for (RecipePart p : inputChain) missing += p.amount;
        int collected = 0;
        for (ItemStack s : collectedItems) collected += s.getCount();
        int total = collected + missing;
        return total > 0 ? (int) Math.round(100.0 * collected / total) : 0;
    }

    public CompoundTag save(HolderLookup.Provider registryAccess) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putInt("currentAction", currentAction.ordinal());
        ListTag inputChainTag = new ListTag();
        for (RecipePart p : inputChain) {
            if (p.amount <= 0) continue;
            CompoundTag t = new CompoundTag();
            t.putString("id", p.id);
            t.putInt("amount", p.amount);
            inputChainTag.add(t);
        }
        tag.put("inputChain", inputChainTag);
        ListTag collectedItemsTag = new ListTag();
        for (ItemStack stack : collectedItems) {
            if (stack.isEmpty()) continue;
            CompoundTag t = new CompoundTag();
            t.putInt("count", stack.getCount());
            t.put("itemTag", stack.copyWithCount(1).save(registryAccess, new CompoundTag()));
            collectedItemsTag.add(t);
        }
        tag.put("collectedItems", collectedItemsTag);
        return tag;
    }
}
