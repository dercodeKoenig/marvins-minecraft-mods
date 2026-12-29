package AgeOfSteam.Blocks.Mechanics.FlyWheel;

import AgeOfSteam.Blocks.Mechanics.Axle.BlockAxleBase;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public abstract class BlockFlyWheelBase extends BlockAxleBase implements EntityBlock, SimpleWaterloggedBlock {

    public BlockFlyWheelBase(Properties p) {
        super(p);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        if (state.getValue(ROTATION_AXIS) == Direction.Axis.Y)
            return Shapes.create(0.25, 0, 0.25, 0.75, 1, 0.75);
        else if (state.getValue(ROTATION_AXIS) == Direction.Axis.X)
            return Shapes.create(0, 0.25, 0.25, 1, 0.75, 0.75);
        else if (state.getValue(ROTATION_AXIS) == Direction.Axis.Z)
            return Shapes.create(0.25, 0.25, 0, 0.75, 0.75, 1);

        else return Shapes.create(0.25, 0.25, 0.25, 0.75, 0.75, 0.75);
    }
}