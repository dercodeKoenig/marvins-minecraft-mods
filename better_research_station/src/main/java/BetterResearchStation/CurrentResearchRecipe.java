package BetterResearchStation;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CurrentResearchRecipe {
    public static final int MAX_STEP_CHUNK = 32;

    public String id = ""; // research id
    public List<ItemStack> inputChain = new ArrayList<>(); // generate a chain of inputs to consume in specific order
    public ResearcherNPC.Action currentAction = ResearcherNPC.Action.COLLECT_MATERIALS;

    public CurrentResearchRecipe() {
        this("");
    }

    public CurrentResearchRecipe(String id) {
        this.id = id;
    }

    public static CurrentResearchRecipe load(HolderLookup.Provider registryAccess, CompoundTag tag) {
        CurrentResearchRecipe c = new CurrentResearchRecipe();
        c.id = tag.getString("id");
        c.currentAction = ResearcherNPC.Action.values()[tag.getInt("currentAction")];
        c.inputChain.clear();
        ListTag missingInputsTag = tag.getList("missingInputs", Tag.TAG_COMPOUND);
        for (int i = 0; i < missingInputsTag.size(); i++) {
            CompoundTag t = missingInputsTag.getCompound(i);
            ItemStack stack = ItemStack.parse(registryAccess, t.get("itemTag")).get();
            stack.setCount(t.getInt("count"));
            c.inputChain.add(stack);
        }
        return c;
    }

    public void restartForResearch() {
        generateRandomInputChain(GoalManager.get(id).researchRequirements);
        currentAction = ResearcherNPC.Action.COLLECT_MATERIALS;
    }

    public void restartForCrafting() {
        copyInputChain(GoalManager.get(id).craftingRequirements);
        currentAction = ResearcherNPC.Action.READ_BOOK;
    }

    public void copyInputChain(List<ItemStack> requirements) {
        this.inputChain.clear();
        for (ItemStack req : requirements) {
            if (req.getCount() > 0) {
                ItemStack copy = req.copy();
                inputChain.add(copy);
            }
        }
    }

    public void generateRandomInputChain(List<ItemStack> requirements) {
        this.inputChain.clear();

        List<ItemStack> pool = new ArrayList<>();
        int totalRemaining = 0;

        for (ItemStack req : requirements) {
            if (req.getCount() > 0) {
                ItemStack copy = req.copy();
                pool.add(copy);
                totalRemaining += copy.getCount();
            }
        }

        while (totalRemaining > 0) {
            int roll = new Random().nextInt(totalRemaining);
            int cumulative = 0;
            ItemStack chosenPoolStack = null;

            for (ItemStack entry : pool) {
                if (entry.getCount() <= 0) continue;
                cumulative += entry.getCount();
                if (roll < cumulative) {
                    chosenPoolStack = entry;
                    break;
                }
            }

            if (chosenPoolStack == null) {
                break;
            }

            int maxChunk = Math.min(chosenPoolStack.getCount(), Math.min(MAX_STEP_CHUNK, chosenPoolStack.getMaxStackSize()));
            int chunkSize = new Random().nextInt(maxChunk) + 1;

            inputChain.add(chosenPoolStack.copyWithCount(chunkSize));
            chosenPoolStack.shrink(chunkSize);
            totalRemaining -= chunkSize;
        }
    }

    public CompoundTag save(HolderLookup.Provider registryAccess) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putInt("currentAction", currentAction.ordinal());
        ListTag missingInputsTag = new ListTag();
        for (ItemStack stack : inputChain) {
            if (stack.isEmpty()) continue;
            CompoundTag t = new CompoundTag();
            t.putInt("count", stack.getCount());
            t.put("itemTag", stack.copyWithCount(1).save(registryAccess, new CompoundTag()));
            missingInputsTag.add(t);
        }
        tag.put("missingInputs", missingInputsTag);
        return tag;
    }
}
