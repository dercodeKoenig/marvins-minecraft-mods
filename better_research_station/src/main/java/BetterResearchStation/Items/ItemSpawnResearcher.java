package BetterResearchStation.Items;

import BetterResearchStation.Registry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class ItemSpawnResearcher extends Item {
    public ItemSpawnResearcher() {
        super(new Properties());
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
