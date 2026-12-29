package AgeOfSteam.Blocks.Mechanics.DistributorGearbox;

import AgeOfSteam.Config.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static AgeOfSteam.Registry.ENTITY_REINFORCED_DISTRIBUTOR_GEARBOX;
import static AgeOfSteam.Registry.ENTITY_WOODEN_DISTRIBUTOR_GEARBOX;

public class BlockReinforcedDistributorGearbox extends BlockDistributorGearboxbase{

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ENTITY_REINFORCED_DISTRIBUTOR_GEARBOX.get().create(pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Max Stress: "+ Config.INSTANCE.reinforced_distributor_gearbox_max_stress));
        tooltipComponents.add(Component.literal("Friction: "+Config.INSTANCE.reinforced_distributor_gearbox_friction));
        tooltipComponents.add(Component.literal("Inertia: "+ Config.INSTANCE.reinforced_distributor_gearbox_inertia));
    }
}
