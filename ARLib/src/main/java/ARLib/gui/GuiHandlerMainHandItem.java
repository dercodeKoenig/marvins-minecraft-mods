package ARLib.gui;

import ARLib.gui.modules.GuiModuleBase;
import ARLib.network.PacketBlockEntity;
import ARLib.network.PacketPlayerMainHand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.*;


// a guiHandler for items does not support networking because you can only have one guiHandler for the Item class
// you will rely on nbt of the itemstack and the client tick to manually update gui information
// you do not serverTick on this guiHandler
public class GuiHandlerMainHandItem extends GuiHandlerBase {

    public GuiHandlerMainHandItem() {
        super();
    }

    @Override
    public void onGuiClientTick(Player player) {
        // use this to update the gui with nbt data from the current itemstack in your hand
    }

    @Override
    public void sendToServer(CompoundTag tag) {
        PacketDistributor.sendToServer(new PacketPlayerMainHand(tag));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CompoundTag tag) {
        PacketDistributor.sendToPlayer(player, new PacketPlayerMainHand(tag));
    }
}
