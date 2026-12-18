package ARLib.gui;

import ARLib.network.PacketBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class GuiHandlerBlockEntity extends GuiHandlerBase {

    public BlockEntity parentBE;
    public float maxDistance = 8;

    public GuiHandlerBlockEntity(BlockEntity parentBlockEntity) {
        super();
        this.parentBE = parentBlockEntity;
    }

    @Override
    public void sendToServer(CompoundTag tag) {
        PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(parentBE, tag));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CompoundTag tag) {
        PacketDistributor.sendToPlayer(player, PacketBlockEntity.getBlockEntityPacket(parentBE, tag));
    }

    @Override
    public void serverTick() {
        super.serverTick();
        if (!playersTrackingGui.isEmpty()) {
            for (UUID uid : playersTrackingGui.keySet()) {
                Entity entity = ((ServerLevel) parentBE.getLevel()).getEntity(uid);
                if (entity instanceof ServerPlayer player && entity.position().distanceTo(parentBE.getBlockPos().getCenter()) > maxDistance) {
                    onGuiCloseServer(uid);
                    signalCloseGui(player);
                }
            }
        }
    }
}
