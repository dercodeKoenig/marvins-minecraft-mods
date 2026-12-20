package AOSQuarry.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class Utils {
    public static CompoundTag serializeVec3(Vec3 v) {
        CompoundTag Tag = new CompoundTag();
        if (v == null) {
            Tag.putInt("null", 0);
        } else {
            Tag.putDouble("x", v.x);
            Tag.putDouble("y", v.y);
            Tag.putDouble("z", v.z);
        }
        return Tag;
    }

    public static Vec3 deSerializeVec3(CompoundTag tag) {
        if (tag.contains("null")) return null;
        return new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
    }

    public static List<ItemStack> getDropsForPosition(ServerLevel serverLevel, BlockPos p, List<ItemStack> tools) {
        BlockState s = serverLevel.getBlockState(p);
        ItemStack toolUsed = ItemStack.EMPTY;
        for (ItemStack tool : tools) {
            if (tool.isCorrectToolForDrops(s)) {
                toolUsed = tool;
                break;
            }
        }
        LootParams.Builder paramsBuilder = new LootParams.Builder(serverLevel)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(p))
                .withParameter(LootContextParams.TOOL, toolUsed)
                .withParameter(LootContextParams.BLOCK_STATE, s);
        return s.getDrops(paramsBuilder);
    }
}
