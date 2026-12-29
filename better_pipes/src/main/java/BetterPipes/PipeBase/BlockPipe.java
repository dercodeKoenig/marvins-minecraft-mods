package BetterPipes.PipeBase;

import AgeOfSteam.Blocks.Mechanics.CrankShaft.BlockCrankShaftBase;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.EntityCrankShaftBase;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.ICrankShaftConnector;
import BetterPipes.Tank.BlockTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

import static BetterPipes.Registry.*;

abstract public class BlockPipe extends Block implements EntityBlock {
    public static Map<Direction, EnumProperty<ConnectionState>> connections = new HashMap<>();

    static {
        for (Direction i : Direction.values()) {
            connections.put(i, EnumProperty.create(i.getName(), ConnectionState.class));
        }
    }

    public BlockPipe() {
        super(BlockBehaviour.Properties.of().noOcclusion().strength(1.0f).instabreak());
        BlockState state = this.stateDefinition.any();
        for (Direction i : Direction.values()) {
            state = state.setValue(connections.get(i), ConnectionState.NONE);
        }
        this.registerDefaultState(state);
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if(level.isClientSide)
            return InteractionResult.SUCCESS;

        if (!level.isClientSide) {
            BlockEntity tile = level.getBlockEntity(pos);
            if (tile instanceof EntityPipe pipe) {
                if (player.isShiftKeyDown()) {
                    Direction hitFace = hitResult.getDirection();
                    if (pipe.pumpUpgradeSide == hitFace) {
                        // remove pump upgrade
                        pipe.installAutoPumpUpgrade(null);
                    } else if (state.getValue(BlockPipe.connections.get(hitFace)) == ConnectionState.CONNECTED) {
                        // set to extract mode
                        level.setBlock(pos, state.setValue(BlockPipe.connections.get(hitFace), ConnectionState.EXTRACTION), 3);
                    } else if (state.getValue(BlockPipe.connections.get(hitFace)) == ConnectionState.EXTRACTION) {
                        // set to blocked mode
                        pipe.blockedSides.put(hitFace, true);
                        level.setBlock(pos, state.setValue(BlockPipe.connections.get(hitFace), ConnectionState.NONE), 3);
                    } else if (state.getValue(BlockPipe.connections.get(hitFace)) == ConnectionState.STRUCTURE) {
                        // set structure also to blocked mode so you can remove legs
                        pipe.blockedSides.put(hitFace, true);
                        level.setBlock(pos, state.setValue(BlockPipe.connections.get(hitFace), ConnectionState.NONE), 3);
                    } else if (pipe.blockedSides.get(hitFace) == true) {
                        // disable blocked mode
                        pipe.blockedSides.put(hitFace, false);
                        level.setBlock(pos, updateFromNeighbourShapes(state, level, pos), 3);
                    } else if (level.getBlockEntity(pos.relative(hitFace)) instanceof EntityPipe otherPipe && otherPipe.blockedSides.get(hitFace.getOpposite()) == true) {
                        // disable blocked mode of neighbor
                        otherPipe.blockedSides.put(hitFace.getOpposite(), false);
                        level.setBlock(pos, updateFromNeighbourShapes(state, level, pos), 3);
                    } else if (state.getValue(BlockPipe.connections.get(hitFace.getOpposite())) == ConnectionState.STRUCTURE) {
                        // if the opposite side is structure, disable it in case you can not reach other side
                        pipe.blockedSides.put(hitFace.getOpposite(), true);
                        level.setBlock(pos, updateFromNeighbourShapes(state, level, pos), 3);
                    } else if (pipe.blockedSides.get(hitFace.getOpposite()) == true) {
                        // disable blocked mode on other side
                        pipe.blockedSides.put(hitFace.getOpposite(), false);
                        level.setBlock(pos, updateFromNeighbourShapes(state, level, pos), 3);
                    }
                    pipe.setChanged();
                    return InteractionResult.SUCCESS;
                }
                if (!player.isShiftKeyDown()) {
                    if (pipe.hasAnyPumpUpgrades()) {
                        boolean active = pipe.toggleAutoPump();
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal("Automatic Pump: " + (active ? "ACTIVE" : "INACTIVE")), true);
                        return InteractionResult.SUCCESS;
                    }
                }
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof EntityPipe pipe && !pipe.isValidBlockState(newState)) {
            if (pipe.pumpUpgradeSide != null) {
                popResource(level, pos, new ItemStack(AUTO_PUMP_UPGRADE.get()));
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        // required because we can connect to fluid handlers
        level.setBlock(pos, updateFromNeighbourShapes(state, level, pos), 3);
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 2;
    }

    public void updateTankCons(EntityPipe pipe, BlockState neighborState, Direction direction) {
        if (neighborState.getBlock() instanceof BlockTank) {
            if (direction == Direction.EAST) pipe.tankEast = true;
            if (direction == Direction.WEST) pipe.tankWest = true;
            if (direction == Direction.NORTH) pipe.tankNorth = true;
            if (direction == Direction.SOUTH) pipe.tankSouth = true;
        } else {
            if (direction == Direction.EAST) pipe.tankEast = false;
            if (direction == Direction.WEST) pipe.tankWest = false;
            if (direction == Direction.NORTH) pipe.tankNorth = false;
            if (direction == Direction.SOUTH) pipe.tankSouth = false;
        }
        pipe.setChanged();
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {

        BlockEntity tile = level.getBlockEntity(pos);
        if (!(tile instanceof EntityPipe pipe)) return state;

        // i am aware that this doesnt update the extension if you place a pump upgrade next to a tenk
        // because its not a real blockstate change but its not a critical bug
        updateTankCons(pipe, neighborState, direction);

        if (pipe.pumpUpgradeSide == direction || pipe.blockedSides.get(direction)) {
            state = state.setValue(connections.get(direction), ConnectionState.NONE);
            pipe.connections.get(direction).tank.setFluid(FluidStack.EMPTY);
        } else if (pipe.connections.get(direction).neighborFluidHandler() != null) {
            ConnectionState current = state.getValue(connections.get(direction));
            if (current != ConnectionState.CONNECTED && current != ConnectionState.EXTRACTION)
                state = state.setValue(connections.get(direction), ConnectionState.CONNECTED);
        } else {
            if (neighborState.isFaceSturdy(level, neighborPos, direction.getOpposite(), SupportType.CENTER)) {
                state = state.setValue(connections.get(direction), ConnectionState.STRUCTURE);
            } else {
                state = state.setValue(connections.get(direction), ConnectionState.NONE);
            }
            pipe.connections.get(direction).tank.setFluid(FluidStack.EMPTY);
            pipe.blockedSides.put(direction, false);
            pipe.setChanged();
        }

        BlockEntity other = level.getBlockEntity(neighborPos);
        if (other instanceof EntityCrankShaftBase cs &&
                cs.myType == ICrankShaftConnector.CrankShaftType.SMALL &&
                cs.getMechanicalBlock(direction.getOpposite()) != null &&
                cs.getBlockEntity().getBlockState().getValue(BlockCrankShaftBase.ROTATION_AXIS) != direction.getAxis() &&
                pipe.pumpUpgradeSide == null
        ) {
            if (pipe.crankShaftSide == null) {
                pipe.crankShaftSide = direction;
            }
        } else {
            if (pipe.crankShaftSide == direction)
                pipe.crankShaftSide = null;
        }

        return state;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return EntityPipe::tick;
    }

    public enum ConnectionState implements StringRepresentable {
        NONE("none"),
        CONNECTED("connection"),
        EXTRACTION("extraction"),
        STRUCTURE("structure");

        private final String name;

        ConnectionState(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }
}