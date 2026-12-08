package AOSSteamEngine;

import ARLib.network.INetworkTagReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedList;
import java.util.List;

import static AOSSteamEngine.Registry.ENTITY_SOLID_FIREBOX;

public class EntitySolidFirebox extends EntityBoilerBase implements INetworkTagReceiver {

    public EntitySolidFirebox(BlockPos pos, BlockState blockState) {
        super(ENTITY_SOLID_FIREBOX.get(), pos, blockState);
    }

    @Override
    public void onLoad() {

    }


    public void tick() {
        if (level.getGameTime() % 100 == 0 && getBlockPos().equals(getMasterPos()))
            System.out.println(getBlockPos() + " is master");
    }

    @Override
    public void onStructureComplete(List<BlockPos> children) {
        for (BlockPos p : children) {
            System.out.println(p + ":" + level.getBlockState(p));
        }
        System.out.println(children.size());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer serverPlayer) {
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
    }
}
