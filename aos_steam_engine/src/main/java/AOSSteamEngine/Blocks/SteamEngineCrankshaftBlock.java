package AOSSteamEngine.Blocks;

import AOSSteamEngine.BlockEntities.EntitySteamEngineCrankshaft;
import ARLib.multiblockCore.BlockMultiblockMaster;
import ARLib.multiblockCore.BlockMultiblockPart;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;

import static AOSSteamEngine.Registry.ENTITY_STEAM_ENGINE;
import static AOSSteamEngine.Registry.ENTITY_STEAM_ENGINE_CRANKSHAFT;

public class SteamEngineCrankshaftBlock extends BlockMultiblockPart implements EntityBlock {

    public SteamEngineCrankshaftBlock() {
        super(Properties.of().strength(1).noOcclusion());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_STEAM_ENGINE_CRANKSHAFT.get().create(blockPos, blockState);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Nonnull
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (x, y, z, tank) -> ((EntitySteamEngineCrankshaft) tank).tick();
    }

}
