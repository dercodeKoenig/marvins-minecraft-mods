package AWGenerators.WindMill;

import ARLib.multiblockCore.BlockMultiblockPart;
import ARLib.utils.BlockIdentifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.HashSet;


public class BlockWindMillBlade extends BlockMultiblockPart {

    public BlockWindMillBlade() {
        super(Properties.of().noOcclusion().strength(0.5f));
    }

    public void notifyMaster(Level level, BlockPos pos, HashSet<BlockPos> workedPositions) {
        if (!workedPositions.contains(pos)) {
            workedPositions.add(pos);
            for (Direction i : Direction.values()) {
                BlockPos other = pos.relative(i);
                if (level.getBlockEntity(other) instanceof EntityWindMillGenerator e) {
                    e.scanStructure();
                }
                if (level.getBlockState(other).getBlock() instanceof BlockWindMillBlade b) {
                    b.notifyMaster(level, other, workedPositions);
                }
            }
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        notifyMaster(level, pos, new HashSet<>());
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentBlockState, Direction side) {
        return state.getValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED)) {
            return Shapes.empty();
        } else {
            return Shapes.block();
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!newState.is(this))
            notifyMaster(level, pos, new HashSet<>());
    }
}
