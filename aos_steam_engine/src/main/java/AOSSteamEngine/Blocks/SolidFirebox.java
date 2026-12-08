package AOSSteamEngine.Blocks;

import AOSSteamEngine.BlockEntities.EntitySolidFirebox;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import static AOSSteamEngine.Registry.ENTITY_SOLID_FIREBOX;

public class SolidFirebox extends BoilerPartBase implements EntityBlock, IFireBoxBlock {


    public SolidFirebox() {
        super(Properties.of().strength(1));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_SOLID_FIREBOX.get().create(blockPos, blockState);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (x, y, z, tank) -> ((EntitySolidFirebox) tank).tick();
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if(level.getBlockEntity(pos) instanceof EntitySolidFirebox b && !b.isValidBlockState(newState)){
            b.popInventory();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
