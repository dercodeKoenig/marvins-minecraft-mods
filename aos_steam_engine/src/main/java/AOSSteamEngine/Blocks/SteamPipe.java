package AOSSteamEngine.Blocks;

import BetterPipes.PipeBase.BlockPipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import static AOSSteamEngine.Registry.ENTITY_STEAM_PIPE;

public class SteamPipe extends BlockPipe {

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return ENTITY_STEAM_PIPE.get().create(blockPos, blockState);
    }
}
