package BetterResearchStation.Blocks;

import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import BetterResearchStation.BlockEntities.EntityResearchStation;
import BetterResearchStation.Registry;
import BetterResearchStation.Utils.ItemUtils;
import BetterResearchStation.Utils.StationShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockPlaceholder extends Block {
    public BlockPlaceholder() {
        super(Properties.of()
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY)
                .destroyTime(0.5f)
                .sound(SoundType.WOOD)
                .noLootTable()
                .noTerrainParticles()
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockPos station = pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise());
        BlockState stationState = level.getBlockState(station);
        if (stationState.getBlock() instanceof EngineeringStation) {
            ((EngineeringStation)Registry.ENGINEERING_STATION.get()).useWithoutItem(stationState, level, station, player, hitResult);
        }
        if (stationState.getBlock() instanceof ResearchStation) {
            ((ResearchStation)Registry.RESEARCH_STATION.get()).useWithoutItem(stationState, level, station, player, hitResult);
        }
        return InteractionResult.SUCCESS_NO_ITEM_USED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return StationShapes.GHOST[state.getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue()];
    }

    @Override
    public boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        BlockPos station = pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise());
        if (level.getBlockState(station).getBlock() instanceof EngineeringStation)
            level.destroyBlock(station, true);
        if (level.getBlockState(station).getBlock() instanceof ResearchStation)
            level.destroyBlock(station, true);
        super.onRemove(state, level, pos, newState, moved);
    }
}
