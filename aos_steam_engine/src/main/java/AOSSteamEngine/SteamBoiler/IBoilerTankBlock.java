package AOSSteamEngine.SteamBoiler;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public interface IBoilerTankBlock {
    int getWaterCapacity(BlockState state, BlockPos pos, Level l);
    List<Direction> getOutputValveDirections(BlockState state, BlockPos pos, Level l);
}
