package BetterResearchStation.Utils;

import ARLib.utils.RecipePart;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static ARLib.utils.ItemUtils.getItemStackFromid;
import static ARLib.utils.ItemUtils.getItemsFromTag;
import static BetterResearchStation.Registry.AOS_WOODEN_HAMMER;
import static BetterResearchStation.Registry.IE_HAMMER;
import static BetterResearchStation.Registry.IRON_QUILL;

public class ItemUtils {

    public static int TICKS_PER_ITEM = 20;

    // ids are resolved at use time, never at class load: registry contents (including our own items)
    // only exist after the registering mod has been constructed
    public static boolean isItem(ItemStack stack, ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.get(id);
        return item != null && !stack.isEmpty() && stack.is(item);
    }

    public static boolean isHammer(ItemStack stack) {
        return isItem(stack, AOS_WOODEN_HAMMER) || isItem(stack, IE_HAMMER);
    }

    public static boolean isQuill(ItemStack stack) {
        return isItem(stack, IRON_QUILL);
    }

    public static ItemStack getItemStackFromIdOrTag(String id, int count, RegistryAccess registry, long gameTime) {
        List<Item> itemsInTag = getItemsFromTag(id, registry);
        if (itemsInTag != null && !itemsInTag.isEmpty()) {
            int index = (int) ((gameTime / TICKS_PER_ITEM) % itemsInTag.size());
            return new ItemStack(itemsInTag.get(index), count);
        }
        return getItemStackFromid(id, count);
    }

    public static List<ItemStack> toDisplayStacks(Iterable<RecipePart> parts, long gameTime, RegistryAccess registryAccess) {
        Map<String, Integer> amounts = new LinkedHashMap<>(); // keeps recipe order
        for (RecipePart p : parts)
            amounts.merge(p.id, p.amount, Integer::sum);
        List<ItemStack> result = new LinkedList<>();
        amounts.forEach((id, amount) -> {
            ItemStack stack = getItemStackFromIdOrTag(id, amount, registryAccess, gameTime);
            if (stack != null) result.add(stack);
        });
        return result;
    }
}