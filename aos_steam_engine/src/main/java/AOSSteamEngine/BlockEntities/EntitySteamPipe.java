package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Config;
import AOSSteamEngine.Registry;
import AOSSteamEngine.Utils;
import BetterPipes.PipeBase.EntityPipe;
import BetterPipes.PipeBase.PipeConnection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import static AOSSteamEngine.Registry.ENTITY_STEAM_PIPE;

public class EntitySteamPipe extends EntityPipe {

    public EntitySteamPipe(BlockPos pos, BlockState blockState) {
        super(ENTITY_STEAM_PIPE.get(), pos, blockState, Config.INSTANCE.pipeCapacity, Config.INSTANCE.pipeFlowRate);

        // reinit connection tanks to only accept steam fluid
        for(Direction i : Direction.values()) {
            this.connections.get(i).tank = new FluidTank(Config.INSTANCE.pipeCapacity / 2, Utils::isSteam) {
                protected void onContentsChanged() {
                    connections.get(i).parent.setChanged(); // long for this...
                }
            };
        }
    }
}
