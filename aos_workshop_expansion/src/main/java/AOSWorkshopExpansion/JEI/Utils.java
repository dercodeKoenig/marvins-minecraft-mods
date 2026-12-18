package AOSWorkshopExpansion.JEI;

import ARLib.utils.ItemUtils;
import ARLib.utils.RecipePart;
import ARLib.utils.RecipePartWithProbability;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotRichTooltipCallback;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.common.gui.elements.DrawableResource;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public class Utils {
    public static void setSlotItemsFromRecipePart(RecipePart recipePart, IRecipeSlotBuilder slot) {
        String id = recipePart.id;
        int num = recipePart.amount;
        ItemStack required = ItemUtils.getItemStackFromid(id, num);
        if (required != null) {
            slot.addItemStack(required);
        } else {
            ItemStack[] possibleStacks = Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.tryParse(id))).getItems();
            for (int i = 0; i < possibleStacks.length; i++) {
                possibleStacks[i].setCount(num);
                slot.addItemStack(possibleStacks[i]);
            }
        }
        slot.setBackground(new DrawableResource(ResourceLocation.fromNamespaceAndPath("arlib", "textures/gui/gui_item_slot_background.png"), 0, 0, 18, 18, 0, 0, 0, 0, 18, 18), 0, 0);
        slot.addRichTooltipCallback(new IRecipeSlotRichTooltipCallback() {
            @Override
            public void onRichTooltip(IRecipeSlotView iRecipeSlotView, ITooltipBuilder iTooltipBuilder) {
                if (recipePart instanceof RecipePartWithProbability rp) {
                    iTooltipBuilder.add(Component.literal(rp.p * 100 + "%"));
                }
            }
        });
    }
}
