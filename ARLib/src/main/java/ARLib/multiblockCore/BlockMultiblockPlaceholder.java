package ARLib.multiblockCore;

import ARLib.network.PacketBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedList;
import java.util.List;

import static ARLib.ARLibRegistry.ENTITY_PLACEHOLDER;

public class BlockMultiblockPlaceholder extends BlockMultiblockPart implements EntityBlock {
    //public final Map<BlockPos, BlockState> replacedStates = new HashMap<>();

    public BlockMultiblockPlaceholder(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_PLACEHOLDER.get().create(blockPos, blockState);
    }


    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        BlockEntity me = world.getBlockEntity(pos);
        if (me instanceof EntityMultiblockPlaceholder emp) {
            return emp.replacedState.getBlock().defaultBlockState().getShape(world, pos, context);
        }
        return Shapes.create(0.25, 0.25, 0.25, 0.75, 0.75, 0.75);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity me = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if(me instanceof EntityMultiblockPlaceholder placeholder){
            return placeholder.replacedState.getDrops(params);
        }
        return new LinkedList<>();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }
}