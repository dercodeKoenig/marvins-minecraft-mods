package AOSSteamEngine.SteamBoiler;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public interface IFireBoxBlock {
    static boolean canJoin(Level l, BlockPos p1, BlockPos p2) {
        return canJoin(l.getBlockState(p1), l.getBlockState(p2));
    }

    static boolean canJoin(BlockState s1, BlockState s2) {
        return s1.getBlock() == s2.getBlock();
    }
}
