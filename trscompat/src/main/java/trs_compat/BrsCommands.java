package trs_compat;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Locale;

/**
 * The /brs command: marks researches complete in the held Better Research Station
 * research book. Kept in its own class so every reference to BRS internals lives here.
 */
public final class BrsCommands {
    private BrsCommands() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("brs")
                        // Permission level 2 = OP-equivalent (opped players get op-permission-level,
                        // default 4; plain players are 0 and get blocked).
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("research", StringArgumentType.word())
                                .executes(ctx -> unlockResearch(ctx.getSource(), StringArgumentType.getString(ctx, "research")))));
    }

    private static int unlockResearch(CommandSourceStack source, String arg) {
        ItemStack book = source.getPlayer() == null ? ItemStack.EMPTY : source.getPlayer().getMainHandItem();
        if (!(book.getItem() instanceof BetterResearchStation.Items.ItemResearchBook)) {
            source.sendFailure(Component.literal("Hold a Better Research Station research book in your main hand.").withStyle(ChatFormatting.RED));
            return 0;
        }
        if (arg.equalsIgnoreCase("all")) {
            var all = BetterResearchStation.RecipeManagement.ResearchRecipeManager.all();
            for (String id : all) {
                BetterResearchStation.Items.ItemResearchBook.setResearchComplete(id, book);
            }
            source.sendSuccess(() -> Component.literal("Unlocked all " + all.size() + " researches in the held book.").withStyle(ChatFormatting.GREEN), true);
            return all.size();
        }
        String id = arg.toLowerCase(Locale.ROOT);
        if (!BetterResearchStation.RecipeManagement.ResearchRecipeManager.all().contains(id)) {
            source.sendFailure(Component.literal("Unknown research: " + arg).withStyle(ChatFormatting.RED));
            return 0;
        }
        BetterResearchStation.Items.ItemResearchBook.setResearchComplete(id, book);
        source.sendSuccess(() -> Component.literal("Unlocked research: " + id).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }
}