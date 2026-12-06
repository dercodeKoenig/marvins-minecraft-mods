package AOSQuarry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.*;

public class StructurePipe extends Block {
    public static Map<Direction, BooleanProperty> connections = new HashMap<>();

    static {
        for (Direction i : Direction.values()) {
            connections.put(i, BooleanProperty.create(i.getName()));
        }
    }


    public StructurePipe() {
        super(Properties.of().noOcclusion().noLootTable().instabreak().pushReaction(PushReaction.DESTROY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction i : Direction.values()) {
            builder.add(connections.get(i));
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Shapes.create(0.25, 0.25, 0.25, 0.75, 0.75, 0.75);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (neighborState.is(this)) state = state.setValue(connections.get(direction), true);
        else state = state.setValue(connections.get(direction), false);
        return state;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        // scan along structure to find quarry and tell it structure is invalid
        Set<BlockPos> checked = new HashSet<>();
        LinkedList<BlockPos> queue = new LinkedList<>();
        queue.add(pos);
        while (!queue.isEmpty()) {
            BlockPos next = queue.pollFirst();
            if (checked.contains(next))
                continue;
            checked.add(next);
            for (Direction i : Direction.values()) {
                BlockPos other = next.relative(i);
                if (level.getBlockState(other).is(this)) {
                    queue.add(other);
                }
                if (level.getBlockEntity(other) instanceof EntityQuarry quarry) {
                    quarry.markStructureIncomplete();
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
