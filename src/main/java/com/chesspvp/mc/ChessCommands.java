package com.chesspvp.mc;

import com.chesspvp.core.Piece;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.Collection;

/**
 * /chess                      your piece sheet
 * /chess info | list          your piece sheet | all pieces
 * /chess set &lt;players&gt; &lt;piece&gt;   (moderators) choose a piece
 * /chess reroll &lt;players&gt;       (moderators) roll a random piece without a die
 * /chess resetcooldowns &lt;players&gt; (moderators)
 * /chess reload               (moderators) re-read config/chesspvp.json
 */
public final class ChessCommands {
    private ChessCommands() {}

    private static boolean isModerator(CommandSourceStack source) {
        return source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR);
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("chess")
                    .executes(ChessCommands::info)
                    .then(Commands.literal("info").executes(ChessCommands::info))
                    .then(Commands.literal("list").executes(ChessCommands::list));

            var setTargets = Commands.argument("targets", EntityArgument.players());
            for (Piece piece : Piece.values()) {
                setTargets.then(Commands.literal(piece.id()).executes(ctx -> set(ctx, piece)));
            }
            root.then(Commands.literal("set").requires(ChessCommands::isModerator).then(setTargets));

            root.then(Commands.literal("reroll").requires(ChessCommands::isModerator)
                    .then(Commands.argument("targets", EntityArgument.players()).executes(ChessCommands::reroll)));
            root.then(Commands.literal("resetcooldowns").requires(ChessCommands::isModerator)
                    .then(Commands.argument("targets", EntityArgument.players()).executes(ChessCommands::resetCooldowns)));
            root.then(Commands.literal("reload").requires(ChessCommands::isModerator).executes(ChessCommands::reload));

            dispatcher.register(root);
        });
    }

    private static int info(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.translatable("msg.chesspvp.players_only"));
            return 0;
        }
        ChessManager.sendInfo(player);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        for (Component line : Texts.pieceOverview()) {
            ctx.getSource().sendSuccess(() -> line, false);
        }
        return Piece.values().length;
    }

    private static int set(CommandContext<CommandSourceStack> ctx, Piece piece) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer target : targets) {
            ChessManager.adminSet(target, piece);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.chesspvp.cmd.set", targets.size(), Texts.pieceTag(piece)), true);
        return targets.size();
    }

    private static int reroll(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer target : targets) {
            ChessManager.adminReroll(target);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.chesspvp.cmd.reroll", targets.size()), true);
        return targets.size();
    }

    private static int resetCooldowns(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer target : targets) {
            ChessManager.adminResetCooldowns(target);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.chesspvp.cmd.resetcd", targets.size()), true);
        return targets.size();
    }

    private static int reload(CommandContext<CommandSourceStack> ctx) {
        if (ConfigIO.load()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("msg.chesspvp.cmd.reload").withStyle(ChatFormatting.GREEN), true);
            return 1;
        }
        ctx.getSource().sendFailure(Component.translatable("msg.chesspvp.cmd.reload_failed"));
        return 0;
    }
}
