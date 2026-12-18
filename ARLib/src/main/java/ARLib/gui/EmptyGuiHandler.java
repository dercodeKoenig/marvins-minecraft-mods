package ARLib.gui;

import ARLib.gui.modules.GuiModuleBase;
import ARLib.network.PacketPlayerMainHand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

// just empty base
public class EmptyGuiHandler extends GuiHandlerBase {

    @Override
    public void sendToServer(CompoundTag tag) {}

    @Override
    public void sendToPlayer(ServerPlayer player, CompoundTag tag) {}

    @Override
    public void onGuiClientTick(Player player) {}
}
