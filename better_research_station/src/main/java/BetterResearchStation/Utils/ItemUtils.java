package BetterResearchStation.Utils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import static BetterResearchStation.Registry.AOS_WOODEN_HAMMER;
import static BetterResearchStation.Registry.IE_HAMMER;
import static BetterResearchStation.Registry.IRON_QUILL;

public class ItemUtils {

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
}