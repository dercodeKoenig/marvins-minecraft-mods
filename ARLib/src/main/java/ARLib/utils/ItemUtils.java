package ARLib.utils;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public class ItemUtils {

    public static boolean matches(String identifier, FluidStack stack) {
        ResourceLocation rl = ResourceLocation.tryParse(identifier);
        if (rl == null) return false;
        if (stack.isEmpty()) return false;
        return stack.is(TagKey.create(Registries.FLUID, rl)) || stack.getFluidHolder().is(rl);
    }

    public static boolean matches(String identifier, ItemStack stack) {
        ResourceLocation rl = ResourceLocation.tryParse(identifier);
        if (rl == null) return false;
        if (stack.isEmpty()) return false;
        return stack.is(TagKey.create(Registries.ITEM, rl)) || stack.getItemHolder().is(rl);
    }

    public static List<Item> getItemsFromTag(String tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag);
        if (id == null) return List.of();

        TagKey<Item> tagKey = TagKey.create(Registries.ITEM, id);
        var x = BuiltInRegistries.ITEM.getTag(tagKey);
        if (x.isPresent())
            return x.get().stream().map((holder) -> holder.value()).toList();
        return List.of();
    }

    public static List<Fluid> getFluidsFromTag(String tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag);
        if (id == null) return List.of();

        TagKey<Fluid> tagKey = TagKey.create(Registries.FLUID, id);
        var x = BuiltInRegistries.FLUID.getTag(tagKey);
        if (x.isPresent())
            return x.get().stream().map((holder) -> holder.value()).toList();
        return List.of();
    }

    public static ItemStack getItemStackFromId(String id, int count) {
        ResourceLocation itemId = ResourceLocation.tryParse(id);
        Item item = BuiltInRegistries.ITEM.get(itemId);
        if (item == Items.AIR) return null; // id does not exist
        return new ItemStack(item, count);
    }

    public static FluidStack getFluidStackFromId(String id, int amount) {
        ResourceLocation fluidId = ResourceLocation.tryParse(id);
        Fluid fluid = BuiltInRegistries.FLUID.get(fluidId);
        if (fluid == Fluids.EMPTY) return null; // id does not exist
        return new FluidStack(fluid, amount);
    }

    public static ItemStack getItemStackFromIdOrTag(String idOrTag, int count) {
        List<Item> items = getItemsFromTag(idOrTag);
        if (!items.isEmpty()) {
            return new ItemStack(items.getFirst(), count);
        }
        return getItemStackFromId(idOrTag, count);
    }

    public static FluidStack getFluidStackFromIdOrTag(String idOrTag, int amount) {
        List<Fluid> fluids = getFluidsFromTag(idOrTag);
        if (!fluids.isEmpty()) {
            return new FluidStack(fluids.getFirst(), amount);
        }
        return getFluidStackFromId(idOrTag, amount);
    }

}
