package BetterResearchStation.Items;

import BetterResearchStation.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

public class ItemSpawnResearcher extends Item {
    public ItemSpawnResearcher() {
        super(new Properties());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.literal("Automatically works researches & crafting recipes and takes items from nearby inventories."));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel l) {
            context.getItemInHand().shrink(1);
            Registry.ENTITY_RESEARCHER.get().spawn(l, context.getClickedPos().above(), MobSpawnType.SPAWN_EGG);
        }
        return InteractionResult.SUCCESS;
    }
}
