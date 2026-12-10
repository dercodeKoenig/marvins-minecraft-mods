package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Blocks.BoilerTank;
import ARLib.multiblockCore.EntityMultiblockMaster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static AOSSteamEngine.Registry.*;
import static AOSWorkshopExpansion.Registry.WOODMILL;
import static AgeOfSteam.Registry.CASING_SLAB;

public class EntitySteamEngine extends EntityMultiblockMaster {

    public EntitySteamEngine(BlockPos pos, BlockState blockState) {
        super(ENTITY_STEAM_ENGINE.get(), pos, blockState);
    }

    public static Object[][][] structure = {
            {{'C'}, {'c'}, {'C'}}
    };
    public static HashMap<Character, List<Block>> charMapping = new HashMap<>();

    static {
        List<Block> c = new ArrayList<>();
        c.add(STEAM_ENGINE.get());
        charMapping.put('c', c);

        List<Block> C = new ArrayList<>();
        C.add(CASING_SLAB.get());
        charMapping.put('C', C);
    }

    @Override
    public Object[][][] getStructure() {
        return structure;
    }

    @Override
    public HashMap<Character, List<Block>> getCharMapping() {
        return charMapping;
    }
}
