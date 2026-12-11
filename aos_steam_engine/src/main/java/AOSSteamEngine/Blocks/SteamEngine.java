package AOSSteamEngine.Blocks;

import AOSSteamEngine.BlockEntities.EntityBoilerTank;
import AOSSteamEngine.BlockEntities.EntitySteamEngine;
import AOSSteamEngine.BlockEntities.EntitySteamEngineCrankshaft;
import AOSSteamEngine.Registry;
import ARLib.multiblockCore.BlockMultiblockMaster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import static AOSSteamEngine.Registry.ENTITY_STEAM_ENGINE;

public class SteamEngine extends BlockMultiblockMaster implements EntityBlock {

    public SteamEngine() {
        super(Properties.of().strength(1).noOcclusion());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_STEAM_ENGINE.get().create(blockPos, blockState);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (x, y, z, tank) -> ((EntitySteamEngine) tank).tick();
    }
}
