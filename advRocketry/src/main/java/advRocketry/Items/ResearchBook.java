package advRocketry.Items;

import advRocketry.Registry.Items;
import advRocketry.Research.Goals;
import advRocketry.Utils.ItemUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ResearchBook extends Item {
    public ResearchBook() {
        super(new Properties().stacksTo(1));
    }

    public static boolean hasDependenciesFilledFor(String id, ItemStack stack){
        List<String> dependencies = Goals.entries.get(id).dependencies;
        for (String i : dependencies){
            if(!isUnlocked(i, stack))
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
        if (stack.getItem().equals(Items.ITEM_RESEARCH_BOOK.get())) {
            CompoundTag stackTag = ItemUtils.getStacktagOrEmpty(stack);
            if (stackTag.contains(id)) {
                CompoundTag t = stackTag.getCompound(id);
                return ResearchEntry.load(t);
            }
            return new ResearchEntry();
        }
        return null;
    }

    public static void setResearchEntry(String id, ResearchEntry entry, ItemStack stack) {
        if (stack.getItem().equals(Items.ITEM_RESEARCH_BOOK.get())) {
            CompoundTag stackTag = ItemUtils.getStacktagOrEmpty(stack);
            stackTag.put(id, entry.save());
            ItemUtils.setTag(stack, stackTag);
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        int completedResearches = 0;
        for (String id : Goals.entries.keySet()) {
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
