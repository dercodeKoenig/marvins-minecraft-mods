package AOSSteamEngine.Blocks;

import AOSSteamEngine.IBoilerPart;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

public class BoilerPartBase extends Block {

    public BoilerPartBase(Properties properties) {
        super(properties);
    }

    void triggerNearbyRescans(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        List<BlockPos> connected = IBoilerPart.resetConnectedParts(level, pos);
        for(BlockPos i : connected){
            if (level.getBlockEntity(i) instanceof IBoilerPart boilerPart) {
                boilerPart.reScan();
            }
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        triggerNearbyRescans(level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockEntity be = level.getBlockEntity(pos);
        if(be instanceof IBoilerPart boilerPart){
            return boilerPart.interact(player, hitResult);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!newState.getBlock().equals(state.getBlock()))
            triggerNearbyRescans(level, pos);
    }
}
