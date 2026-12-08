package AOSSteamEngine;

import ARLib.network.INetworkTagReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.checkerframework.checker.nullness.qual.Nullable;

import static AOSSteamEngine.Registry.ENTITY_BOILER_TANK;

public class EntityBoilerTank extends EntityBoilerBase {

    public EntityBoilerTank(BlockPos pos, BlockState blockState) {
        super(ENTITY_BOILER_TANK.get(), pos, blockState);
    }

    @Override
    public void onLoad() {
    }

    @Override
    public void setMasterPos(@Nullable BlockPos pos) {
        super.setMasterPos(pos);
        level.setBlock(getBlockPos(), Block.updateFromNeighbourShapes(getBlockState(), level, getBlockPos()), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
    }
}
