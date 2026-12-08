package AOSSteamEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;

public class EntityBoilerBase extends BlockEntity implements IBoilerPart {

    BlockPos masterPos;
    List<BlockPos> children = new ArrayList<>();

    public EntityBoilerBase(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    @Override
    public @Nullable BlockPos getMasterPos() {
        return masterPos;
    }

    @Override
    public void setMasterPos(@Nullable BlockPos pos) {
        masterPos = pos;
        setChanged();
    }

    @Override
    public void onStructureComplete(List<BlockPos> children) {
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (masterPos != null)
            tag.put("masterPos", NbtUtils.writeBlockPos(masterPos));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("masterPos"))
            masterPos = NbtUtils.readBlockPos(tag, "masterPos").get();
        ListTag childrenTag = tag.getList("children", Tag.TAG_COMPOUND);
        for (int i = 0; i < childrenTag.size(); i++) {
            children.add(NbtUtils.readBlockPos(childrenTag.getCompound(i), "pos").get());
        }
    }
}
