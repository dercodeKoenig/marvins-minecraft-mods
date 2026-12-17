package AOSSteamEngine.BlockEntities;

import ARLib.multiblockCore.EntityMultiblockMaster;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static AOSSteamEngine.Registry.*;
import static AgeOfSteam.Registry.CASING_SLAB;

public class EntitySteamEngineCrankshaft extends BlockEntity implements IMechanicalBlockProvider, INetworkTagReceiver {

    public int rotationOffset = 0;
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
            return 0.2;
        }

        @Override
        public double getTorqueProduced(Direction direction) {
            return 0;
        }

        @Override
        public double getRotationMultiplierToInside(@Nullable Direction direction) {
            return 1;
        }

        @Override
        public void propagateResetRotation(double rotation, Direction receivingFace, HashSet<AbstractMechanicalBlock> workedPositions) {
            if (!workedPositions.contains(this)) {
                workedPositions.add(this);
                Map<Direction, AbstractMechanicalBlock> connections = this.me.getConnectedParts(this.me, this);
                if (receivingFace != null && !(connections.get(receivingFace).me.getBlockEntity() instanceof EntitySteamEngine)) {
                    rotation += rotationOffset * 90;
                }
                this.currentRotation = rotation;
                for (Direction i : connections.keySet()) {
                    double rotationToOutside = this.currentRotation * this.getRotationMultiplierToOutside(i);
                    if (!(connections.get(i).me.getBlockEntity() instanceof EntitySteamEngine)) {
                        rotationToOutside = (this.currentRotation - (rotationOffset * 90)) * this.getRotationMultiplierToOutside(i);
                    }
                    connections.get(i).propagateResetRotation(rotationToOutside, i.getOpposite(), workedPositions);
                }
            }

        }
    };

    public EntitySteamEngineCrankshaft(BlockPos pos, BlockState blockState) {
        super(ENTITY_STEAM_ENGINE_CRANKSHAFT.get(), pos, blockState);
    }

    @Override
    public void onLoad() {
        myMechanicalBlock.mechanicalOnload();
        if (this.level.isClientSide) {
            CompoundTag i = new CompoundTag();
            i.putUUID("client_onLoad", Minecraft.getInstance().player.getUUID());
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, i), new CustomPacketPayload[0]);
        }
    }

    public void readUpdateTag(CompoundTag tag) {
        if (tag.contains("rotationOffset")) {
            rotationOffset = tag.getInt("rotationOffset");
            myMechanicalBlock.propagateResetRotation(0, null, new HashSet());
        }
    }

    public CompoundTag getUpdateTag() {
        CompoundTag i = new CompoundTag();
        i.putInt("rotationOffset", rotationOffset);
        return i;
    }

    public void incRotationOffset() {
        if (!this.level.isClientSide) {
            rotationOffset++;
            if (rotationOffset > 3) {
                rotationOffset = 0;
            }
            PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) this.level, new ChunkPos(this.getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()), new CustomPacketPayload[0]);
            myMechanicalBlock.propagateResetRotation(this.myMechanicalBlock.currentRotation, null, new HashSet());
            setChanged();
        }
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer serverPlayer) {
        myMechanicalBlock.mechanicalReadServer(compoundTag, serverPlayer);
        if(compoundTag.contains("client_onLoad"))
            PacketDistributor.sendToPlayer(serverPlayer, PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        myMechanicalBlock.mechanicalReadClient(compoundTag);
        readUpdateTag(compoundTag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
        tag.putInt("rotationOffset", rotationOffset);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
        rotationOffset = tag.getInt("rotationOffset");
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction direction) {
        if (direction.getAxis() == getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise().getAxis()) {
            if (level.getBlockEntity(getBlockPos().relative(direction)) instanceof EntitySteamEngineHeavyBearing hb) {
                if (hb.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == direction) {
                    return myMechanicalBlock;
                }
            }
        }
        return null;
    }

    @Override
    public Map<Direction, AbstractMechanicalBlock> getConnectedParts(IMechanicalBlockProvider mechanicalBlockProvider, @javax.annotation.Nullable AbstractMechanicalBlock MechanicalBlock) {
        Map<Direction, AbstractMechanicalBlock> connectedBlocks = IMechanicalBlockProvider.super.getConnectedParts(mechanicalBlockProvider, myMechanicalBlock);
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (level.getBlockEntity(getBlockPos().relative(facing.getOpposite(), 2)) instanceof EntitySteamEngine steamEngine && steamEngine.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == facing) {
            connectedBlocks.put(facing.getOpposite(), steamEngine.myMechanicalBlock);
        }
        return connectedBlocks;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }
}
