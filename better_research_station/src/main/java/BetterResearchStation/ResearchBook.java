package BetterResearchStation;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

import static BetterResearchStation.Registry.ITEM_RESEARCH_BOOK;

public class ResearchBook extends Item {
    public ResearchBook() {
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

    public static boolean hasDependenciesFilledFor(String id, ItemStack stack) {
        List<String> dependencies = GoalManager.get(id).dependencies;
        for (String i : dependencies) {
            if (!isUnlocked(i, stack))
                return false;
        }
        return true;
    }

    public static boolean isUnlocked(String id, ItemStack stack) {
        ResearchEntry e = getResearchEntry(id, stack);
        if (e == null) return false;
        return e.isComplete;
    }

    public static int getAttemptsCompleted(String id, ItemStack stack) {
        ResearchEntry e = getResearchEntry(id, stack);
        if (e == null) return 0;
        return e.attempts;
    }

    public static ResearchEntry getResearchEntry(String id, ItemStack stack) {
        if (stack.getItem().equals(ITEM_RESEARCH_BOOK.get())) {
            CompoundTag stackTag = getStacktagOrEmpty(stack);
            if (stackTag.contains(id)) {
                CompoundTag t = stackTag.getCompound(id);
                return ResearchEntry.load(t);
            }
            return new ResearchEntry();
        }
        return null;
    }

    public static void setResearchEntry(String id, ResearchEntry entry, ItemStack stack) {
        if (stack.getItem().equals(ITEM_RESEARCH_BOOK.get())) {
            CompoundTag stackTag = getStacktagOrEmpty(stack);
            stackTag.put(id, entry.save());
            setTag(stack, stackTag);
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        int completedResearches = 0;
        for (String id : GoalManager.all()) {
            if (getResearchEntry(id, stack).isComplete)
                completedResearches++;
        }
        tooltipComponents.add(Component.literal(
                "Completed Researches: " + completedResearches
        ));
    }

    public static class ResearchEntry {
        public int attempts = 0;
        public boolean isComplete = false;

        public static ResearchEntry load(CompoundTag tag) {
            ResearchEntry e = new ResearchEntry();
            e.attempts = tag.getInt("attempts");
            e.isComplete = tag.getBoolean("isComplete");
            return e;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("attempts", attempts);
            tag.putBoolean("isComplete", isComplete);
            return tag;
        }
    }
}
