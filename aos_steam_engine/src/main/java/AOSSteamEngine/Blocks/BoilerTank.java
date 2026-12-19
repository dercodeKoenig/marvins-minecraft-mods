package AOSSteamEngine.Blocks;

import AOSSteamEngine.BlockEntities.EntityBoilerTank;
import AOSSteamEngine.Registry;
import AOSSteamEngine.SteamBoiler.BoilerPartBase;
import AOSSteamEngine.SteamBoiler.IBoilerTankBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.include.com.google.common.base.Objects;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

import static AOSSteamEngine.Registry.ENTITY_BOILER_TANK;

public class BoilerTank extends BoilerPartBase implements EntityBlock, IBoilerTankBlock {

    public static HashMap<Direction, BooleanProperty> tankConnections = new HashMap<>();
    public static HashMap<Direction, EnumProperty<valve>> valves = new HashMap<>();

    static {
        for (Direction i : List.of(Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH)) {
            tankConnections.put(i, BooleanProperty.create(i.getName()));
        }
        for (Direction i : List.of(Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH, Direction.UP)) {
            valves.put(i, EnumProperty.create("valve_" + i.getName(), valve.class));
        }
    }


    public BoilerTank() {
        super(Properties.of().strength(1).noOcclusion());
        registerDefaultState(defaultBlockState()
                .setValue(tankConnections.get(Direction.EAST), false)
                .setValue(tankConnections.get(Direction.WEST), false)
                .setValue(tankConnections.get(Direction.SOUTH), false)
                .setValue(tankConnections.get(Direction.NORTH), false)
                .setValue(valves.get(Direction.NORTH), valve.none)
                .setValue(valves.get(Direction.SOUTH), valve.none)
                .setValue(valves.get(Direction.EAST), valve.none)
                .setValue(valves.get(Direction.WEST), valve.none)
                .setValue(valves.get(Direction.UP), valve.none)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction i : tankConnections.keySet())
            builder.add(tankConnections.get(i));
        for (Direction i : valves.keySet())
            builder.add(valves.get(i));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_BOILER_TANK.get().create(blockPos, blockState);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!tankConnections.containsKey(direction)) return state;
        BlockEntity b1 = level.getBlockEntity(pos);
        BlockEntity b2 = level.getBlockEntity(neighborPos);
        if (b1 instanceof EntityBoilerTank t1 && b2 instanceof EntityBoilerTank t2) {
            if (Objects.equal(t1.getMasterPos(), t2.getMasterPos()) && t1.getMasterPos() != null) {
                return state.setValue(tankConnections.get(direction), true);
            }
        }
        return state.setValue(tankConnections.get(direction), false);
    }

    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        Direction face = hitResult.getDirection();
        if (state.getValue(valves.get(face)) == valve.none) {
            if (stack.is(Registry.ITEM_VALVE_INPUT.get())) {
                level.setBlock(pos, state.setValue(valves.get(face), valve.input), 3);
                stack.shrink(1);
                triggerNearbyRescans(level, pos);
                return ItemInteractionResult.SUCCESS;
            }
            if (stack.is(Registry.ITEM_VALVE_OUTPUT.get())) {
                level.setBlock(pos, state.setValue(valves.get(face), valve.output), 3);
                stack.shrink(1);
                triggerNearbyRescans(level, pos);
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isShiftKeyDown()) {
            Direction side = hitResult.getDirection();
            if (state.getValue(valves.get(side)) != valve.input) {
                if (state.getValue(valves.get(side)) == valve.input)
                    Block.popResource(level, pos, new ItemStack(Registry.ITEM_VALVE_INPUT.get()));
                if (state.getValue(valves.get(side)) == valve.output)
                    Block.popResource(level, pos, new ItemStack(Registry.ITEM_VALVE_OUTPUT.get()));
                level.setBlock(pos, state.setValue(valves.get(side), valve.none), 3);
                return InteractionResult.SUCCESS;
            }
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!newState.getBlock().equals(state.getBlock())) {
            for (Direction i : valves.keySet()) {
                if (state.getValue(valves.get(i)) == valve.input) {
                    Block.popResource(level, pos, new ItemStack(Registry.ITEM_VALVE_INPUT.get()));
                }
                if (state.getValue(valves.get(i)) == valve.output) {
                    Block.popResource(level, pos, new ItemStack(Registry.ITEM_VALVE_OUTPUT.get()));
                }
            }
        }
    }
    
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.create(1d / 16, 0, 1d / 16, 15d / 16, 1, 15d / 16);
    }

    @Override
    public int getWaterCapacity(BlockState state, BlockPos pos, Level l) {
        return 4000;
    }

    @Override
    public List<Direction> getOutputValveDirections(BlockState state, BlockPos pos, Level l) {
        List<Direction> outputs = new LinkedList<>();
        for(Direction i : valves.keySet()){
            if(state.getValue(valves.get(i)) == valve.output){
                outputs.add(i);
            }
        }
        return outputs;
    }

    public enum valve implements StringRepresentable {
        none,
        output,
        input;

        @Override
        public String getSerializedName() {
            return this.name();
        }
    }
}
