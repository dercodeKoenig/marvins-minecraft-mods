package ARLib.gui;

import ARLib.network.PacketEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;


public class GuiHandlerEntity extends GuiHandlerBase {

    public Entity parentE;
    public float maxDistance = 8;

    public GuiHandlerEntity(Entity parentEntity) {
        super();
        this.parentE = parentEntity;
    }

    @Override
    public void sendToServer(CompoundTag tag) {
        PacketDistributor.sendToServer(PacketEntity.getEntityPacket(parentE, tag));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CompoundTag tag) {
        PacketDistributor.sendToPlayer(player, PacketEntity.getEntityPacket(parentE, tag));
    }

    @Override
    public void serverTick() {
        super.serverTick();
        if (!playersTrackingGui.isEmpty()) {
            for (UUID uid : playersTrackingGui.keySet()) {
                Entity entity = ((ServerLevel) parentE.level()).getEntity(uid);
                if (entity instanceof ServerPlayer player && entity.position().distanceTo(parentE.position()) > maxDistance) {
                    onGuiCloseServer(uid);
                    signalCloseGui(player);
                }
            }
        }
    }

}
