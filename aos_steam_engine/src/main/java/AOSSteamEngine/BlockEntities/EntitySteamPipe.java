package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Config;
import AOSSteamEngine.Registry;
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
    public static int tankCapacity = (int) Config.INSTANCE.Boiler_Valve_Max_Output * 10;
    public static int flowRate = (int) Config.INSTANCE.Boiler_Valve_Max_Output;

    public EntitySteamPipe(BlockPos pos, BlockState blockState) {
        super(ENTITY_STEAM_PIPE.get(), pos, blockState, tankCapacity, flowRate);

        // reinit connection tanks to only accept steam fluid
        for(Direction i : Direction.values()) {
            this.connections.get(i).tank = new FluidTank(tankCapacity / 2, (stack) -> stack.is(Registry.STEAM.get())) {
                protected void onContentsChanged() {
                    connections.get(i).parent.setChanged(); // long for this...
                }
            };
        }
    }
}
