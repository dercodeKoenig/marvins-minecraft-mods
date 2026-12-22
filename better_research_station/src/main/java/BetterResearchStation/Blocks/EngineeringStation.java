package BetterResearchStation.Blocks;

import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import BetterResearchStation.Utils.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import static BetterResearchStation.Blocks.ResearchStation.HAS_BOOK;
import static BetterResearchStation.Registry.ENTITY_ENGINEERING_STATION;

public class EngineeringStation extends Block implements EntityBlock {

    public EngineeringStation() {
        super(Properties.of().destroyTime(0.5f).noOcclusion());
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
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player)
            player.sendSystemMessage(Component.literal("Use a Hammer to advance Crafting, or hire a Researcher NPC."));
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
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof EntityEngineeringStation station && !station.isValidBlockState(newState)) {
            station.popInventory();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return EntityEngineeringStation::tick;
    }
}
