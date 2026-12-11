package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Blocks.BoilerTank;
import AOSSteamEngine.Registry;
import ARLib.multiblockCore.EntityMultiblockMaster;
import ARLib.network.INetworkTagReceiver;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.checkerframework.checker.units.qual.A;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static AOSSteamEngine.Registry.*;
import static AOSWorkshopExpansion.Registry.WOODMILL;
import static AgeOfSteam.Registry.CASING_SLAB;

public class EntitySteamEngine extends EntityMultiblockMaster implements IMechanicalBlockProvider, INetworkTagReceiver {

    public static Object[][][] structure = {
            {
                    {null, 'A', null},
                    {'C', 'a', 'C'},
                    {'C', 'c', 'C'},
            }
    };
    public static HashMap<Character, List<Block>> charMapping = new HashMap<>();

    static {
        List<Block> c = new ArrayList<>();
        c.add(STEAM_ENGINE.get());
        charMapping.put('c', c);

        List<Block> C = new ArrayList<>();
        C.add(CASING_SLAB.get());
        charMapping.put('C', C);

        List<Block> a = new ArrayList<>();
        a.add(Blocks.AIR);
        charMapping.put('a', a);

        List<Block> A = new ArrayList<>();
        A.add(STEAM_ENGINE_CRANKSHAFT.get());
        charMapping.put('A', A);

    }

    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
        @Override
        public double getMaxStress() {
            return 10000;
        }

        @Override
        public double getInertia(Direction direction) {
            return 1;
        }

        @Override
        public double getTorqueResistance(Direction direction) {
            return 1;
        }

        @Override
        public double getTorqueProduced(Direction direction) {
            // the direction is dictated by the steering gear of the model at 115°.
            // the engine can not run the other direction!
            // has to be adjusted per facing
            return -2.5 + Math.abs(internalVelocity);
        }

        @Override
        public double getRotationMultiplierToInside(@org.jetbrains.annotations.Nullable Direction direction) {
            return 1;
        }
    };

    public EntitySteamEngine(BlockPos pos, BlockState blockState) {
        super(ENTITY_STEAM_ENGINE.get(), pos, blockState);
    }

    @Override
    public void onLoad() {
        myMechanicalBlock.mechanicalOnload();
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer serverPlayer) {
        myMechanicalBlock.mechanicalReadServer(compoundTag, serverPlayer);
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        myMechanicalBlock.mechanicalReadClient(compoundTag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
    }

    @Override
    public Object[][][] getStructure() {
        return structure;
    }

    @Override
    public HashMap<Character, List<Block>> getCharMapping() {
        return charMapping;
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction direction) {
        return null;
    }

    @Override
    public Map<Direction, AbstractMechanicalBlock> getConnectedParts(IMechanicalBlockProvider mechanicalBlockProvider, @Nullable AbstractMechanicalBlock MechanicalBlock) {
        Map<Direction, AbstractMechanicalBlock> parts = new HashMap<>();
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (level.getBlockEntity(getBlockPos().relative(facing, 2)) instanceof EntitySteamEngineCrankshaft cs) {
            if (cs.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == facing)
                parts.put(facing, cs.myMechanicalBlock);
        }
        return parts;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }
}
