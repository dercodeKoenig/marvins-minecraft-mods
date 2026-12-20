package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Blocks.BoilerTank;
import AOSSteamEngine.SteamBoiler.EntityBoilerPartBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.checkerframework.checker.nullness.qual.Nullable;

import static AOSSteamEngine.Registry.ENTITY_BOILER_TANK;

public class EntityBoilerTank extends EntityBoilerPartBase {

    public EntityBoilerTank(BlockPos pos, BlockState blockState) {
        super(ENTITY_BOILER_TANK.get(), pos, blockState);
    }

    @Override
    public void setMasterPos(@Nullable BlockPos pos) {
        super.setMasterPos(pos);
        level.setBlock(getBlockPos(), Block.updateFromNeighbourShapes(getBlockState(), level, getBlockPos()), 3);
    }

    public IFluidHandler getFluidHandler(Direction side) {
        if (getMasterPos() != null) {
            if (BoilerTank.valves.containsKey(side)) {
                if (level.getBlockEntity(getMasterPos()) instanceof EntityBoilerPartBase boilerPartBase) {
                    if (getBlockState().getValue(BoilerTank.valves.get(side)) == BoilerTank.valve.input) {
                        return boilerPartBase.waterInputTank;
                    }
                    if (getBlockState().getValue(BoilerTank.valves.get(side)) == BoilerTank.valve.output) {
                        return boilerPartBase.steamTank;
                    }
                }
            }
        }
        return null;
    }
}
