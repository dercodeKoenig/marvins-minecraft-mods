package AOSSteamEngine.Blocks;

import AOSSteamEngine.BlockEntities.EntitySteamEngineCrankshaft;
import AOSSteamEngine.BlockEntities.EntitySteamEngineHeavyBearing;
import ARLib.multiblockCore.BlockMultiblockPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;

import static AOSSteamEngine.Registry.*;

public class SteamEngineHeavyBearing extends BlockMultiblockPart implements EntityBlock {

    public SteamEngineHeavyBearing() {
        super(Properties.of().strength(1).noOcclusion());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_STEAM_ENGINE_HEAVY_BEARING.get().create(blockPos, blockState);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (neighborState.is(STEAM_ENGINE_CRANKSHAFT.get()) && neighborState.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis() == direction.getClockWise().getAxis()) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction.getOpposite());
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
        return updateFromNeighbourShapes(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (x, y, z, e) -> ((EntitySteamEngineHeavyBearing) e).tick();
    }

}
