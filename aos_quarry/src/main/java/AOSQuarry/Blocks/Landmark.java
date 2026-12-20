package AOSQuarry.Blocks;

import AOSQuarry.Registry;
import AOSQuarry.BlockEntities.EntityLandmark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class Landmark extends Block implements EntityBlock {
    protected static final VoxelShape AABB = Block.box((double) 7.0F, (double) 0.0F, (double) 7.0F, (double) 9.0F, (double) 8.0F, (double) 9.0F);

    public Landmark() {
        super(Properties.of()
                .instabreak()
                .noOcclusion()
                .destroyTime(0.2f));
    }

    protected VoxelShape getShape(BlockState p_304673_, BlockGetter p_304919_, BlockPos p_304930_, CollisionContext p_304757_) {
        return AABB;
    }

    protected boolean canSurvive(BlockState p_304413_, LevelReader p_304885_, BlockPos p_304808_) {
        return canSupportCenter(p_304885_, p_304808_.below(), Direction.UP);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return Registry.ENTITY_LANDMARK.get().create(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        // store the activation game time in the block entity; the client side renderer
        // (AOSQuarry.render.RenderLandmark) shows alignment beams for a fixed duration
        if (level.getBlockEntity(pos) instanceof EntityLandmark landmark) {
            landmark.activateBeams();
        }
        // SUCCESS so that a right click is consumed and does not also place a block
        return InteractionResult.SUCCESS;
    }
}
