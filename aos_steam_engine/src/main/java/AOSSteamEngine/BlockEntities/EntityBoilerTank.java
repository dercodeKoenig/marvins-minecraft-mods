package AOSSteamEngine.BlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.checkerframework.checker.nullness.qual.Nullable;

import static AOSSteamEngine.Registry.ENTITY_BOILER_TANK;

public class EntityBoilerTank extends EntityBoilerPartBase {

    public EntityBoilerTank(BlockPos pos, BlockState blockState) {
        super(ENTITY_BOILER_TANK.get(), pos, blockState);
    }

    @Override
    public void setMasterPos(@Nullable BlockPos pos) {
        super.setMasterPos(pos);
        level.setBlock(getBlockPos(), Block.updateFromNeighbourShapes(getBlockState(), level, getBlockPos()), 3);
    }
}
