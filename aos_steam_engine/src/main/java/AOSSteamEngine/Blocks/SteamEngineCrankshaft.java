package AOSSteamEngine.Blocks;

import AOSSteamEngine.BlockEntities.EntitySteamEngineCrankshaft;
import ARLib.multiblockCore.BlockMultiblockPart;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.EntityCrankShaftBase;
import AgeOfSteam.Items.ItemHammer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;

import java.util.HashSet;

import static AOSSteamEngine.Registry.ENTITY_STEAM_ENGINE_CRANKSHAFT;

public class SteamEngineCrankshaft extends BlockMultiblockPart implements EntityBlock, ItemHammer.HammerInteractionBlock {

    public SteamEngineCrankshaft() {
        super(Properties.of().strength(1).noOcclusion());
        isSpecialBlock = true; // so hammer doesnt open gui
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_STEAM_ENGINE_CRANKSHAFT.get().create(blockPos, blockState);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public InteractionResult onHammer(ItemStack hammer, Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
        BlockEntity tile = level.getBlockEntity(pos);
        if (tile instanceof EntitySteamEngineCrankshaft cs) {
            if (!level.isClientSide) {
                cs.incRotationOffset();
                cs.myMechanicalBlock.propagateResetRotation(0.0F, null, new HashSet());
            }
            return InteractionResult.SUCCESS_NO_ITEM_USED;
        } else {
            return InteractionResult.PASS;
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (x, y, z, e) -> ((EntitySteamEngineCrankshaft) e).tick();
    }

}
