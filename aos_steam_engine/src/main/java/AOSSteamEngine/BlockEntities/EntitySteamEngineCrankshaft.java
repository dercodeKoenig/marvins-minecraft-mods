package AOSSteamEngine.BlockEntities;

import ARLib.multiblockCore.EntityMultiblockMaster;
import ARLib.network.INetworkTagReceiver;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static AOSSteamEngine.Registry.*;
import static AgeOfSteam.Registry.CASING_SLAB;

public class EntitySteamEngineCrankshaft extends BlockEntity implements IMechanicalBlockProvider, INetworkTagReceiver {

    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
        @Override
        public double getMaxStress() {
            return 10000;
        }

        @Override
        public double getInertia(Direction direction) {
            return 10;
        }

        @Override
        public double getTorqueResistance(Direction direction) {
            return 1;
        }

        @Override
        public double getTorqueProduced(Direction direction) {
            return 0;
        }

        @Override
        public double getRotationMultiplierToInside(@Nullable Direction direction) {
            return 1;
        }
    };

    public EntitySteamEngineCrankshaft(BlockPos pos, BlockState blockState) {
        super(ENTITY_STEAM_ENGINE_CRANKSHAFT.get(), pos, blockState);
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
    public AbstractMechanicalBlock getMechanicalBlock(Direction direction) {
        if (direction.getAxis() == getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise().getAxis())
            return myMechanicalBlock;
        return null;
    }

    @Override
    public Map<Direction, AbstractMechanicalBlock> getConnectedParts(IMechanicalBlockProvider mechanicalBlockProvider, @javax.annotation.Nullable AbstractMechanicalBlock MechanicalBlock) {
        Map<Direction, AbstractMechanicalBlock> connectedBlocks = IMechanicalBlockProvider.super.getConnectedParts(mechanicalBlockProvider, myMechanicalBlock);
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        for (Direction side : List.of(facing, facing.getOpposite())) {
            if (level.getBlockEntity(getBlockPos().relative(side, 2)) instanceof EntitySteamEngine steamEngine && steamEngine.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == side.getOpposite()) {
                connectedBlocks.put(side, steamEngine.myMechanicalBlock);
            }
        }
        return connectedBlocks;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }
}
