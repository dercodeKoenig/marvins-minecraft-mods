package AOSSteamEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.include.com.google.common.base.Objects;

import java.util.HashMap;
import java.util.List;

import static AOSSteamEngine.Registry.ENTITY_BOILER_TANK;

public class BoilerTank extends BoilerBase implements EntityBlock, IBoilerTankBlock {

    public static HashMap<Direction, BooleanProperty> connections = new HashMap<>();

    static {
        for (Direction i : List.of(Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH)) {
            connections.put(i, BooleanProperty.create(i.getName()));
        }
    }


    public BoilerTank() {
        super(Properties.of().strength(1).noOcclusion());
        registerDefaultState(defaultBlockState()
                .setValue(connections.get(Direction.EAST), false)
                .setValue(connections.get(Direction.WEST), false)
                .setValue(connections.get(Direction.SOUTH), false)
                .setValue(connections.get(Direction.NORTH), false)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction i : connections.keySet())
            builder.add(connections.get(i));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_BOILER_TANK.get().create(blockPos, blockState);
    }

    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!connections.containsKey(direction)) return state;
        BlockEntity b1 = level.getBlockEntity(pos);
        BlockEntity b2 = level.getBlockEntity(neighborPos);
        if (b1 instanceof EntityBoilerTank t1 && b2 instanceof EntityBoilerTank t2) {
            if (Objects.equal(t1.getMasterPos(), t2.getMasterPos()) && t1.getMasterPos() != null) {
                return state.setValue(connections.get(direction), true);
            }
        }
        return state.setValue(connections.get(direction), false);
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter world, BlockPos pos) {
        return 0;
    }
}
