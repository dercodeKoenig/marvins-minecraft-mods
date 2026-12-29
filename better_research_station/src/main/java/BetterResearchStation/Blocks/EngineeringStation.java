package BetterResearchStation.Blocks;

import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import BetterResearchStation.Registry;
import BetterResearchStation.Utils.ItemUtils;
import BetterResearchStation.Utils.StationShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import static BetterResearchStation.Blocks.ResearchStation.HAS_BOOK;
import static BetterResearchStation.Registry.ENTITY_ENGINEERING_STATION;

public class EngineeringStation extends Block implements EntityBlock {

    public EngineeringStation() {
        super(Properties.of()
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY)
                .destroyTime(0.5f)
                .sound(SoundType.WOOD)
        );
        this.registerDefaultState(this.getStateDefinition().any().setValue(HAS_BOOK, false).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_ENGINEERING_STATION.get().create(blockPos, blockState);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
        builder.add(HAS_BOOK);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        BlockPos ghost = context.getClickedPos().relative(facing.getCounterClockWise());
        if (!level.getBlockState(ghost).canBeReplaced()) return null;
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing).setValue(HAS_BOOK, false);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            level.setBlock(pos.relative(facing.getCounterClockWise()), Registry.PLACEHOLDER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing), 3);
        }
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        // hammer right-click advances crafting instead of opening the GUI
        if (ItemUtils.isHammer(player.getMainHandItem()) || ItemUtils.isHammer(player.getOffhandItem())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof EntityEngineeringStation station)
                return station.hammer(player) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof EntityEngineeringStation engineeringStation) engineeringStation.openGui();
        return InteractionResult.SUCCESS_NO_ITEM_USED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return StationShapes.MAIN[state.getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue()];
    }

    @Override
    public boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof EntityEngineeringStation station && !station.isValidBlockState(newState)) {
            station.popInventory();
            BlockPos ghost = pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise());
            if (level.getBlockState(ghost).is(Registry.PLACEHOLDER.get())) {
                level.destroyBlock(ghost, false);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return EntityEngineeringStation::tick;
    }
}
