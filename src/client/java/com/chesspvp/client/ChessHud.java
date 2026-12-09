package com.chesspvp.client;

import com.chesspvp.core.Ability;
import com.chesspvp.core.Cooldowns;
import com.chesspvp.core.LangKeys;
import com.chesspvp.core.Perk;
import com.chesspvp.core.PerkTable;
import com.chesspvp.core.Piece;
import com.chesspvp.core.WeaponType;
import com.chesspvp.mc.ChessData;
import com.chesspvp.mc.ModAttachments;
import com.chesspvp.mc.Weapons;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Small panel in the top-left corner: your piece, both ability cooldowns and the perk of the held weapon. */
public final class ChessHud {
    private static final int PANEL_WIDTH = 138;
    private static final int BACKGROUND = 0x90000000;
    private static final int GREY = 0xFFAAAAAA;
    private static final int BAR_BACKGROUND = 0xFF303030;
    private static final int BAR_COOLING = 0xFF8A8A8A;

    private ChessHud() {}

    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker tickCounter) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.level == null) return;

        ChessData data = player.getAttachedOrElse(ModAttachments.CHESS, ChessData.EMPTY);
        Piece piece = data.piece();
        var font = mc.font;
        int x = 6;
        int y = 6;

        if (piece == null) {
            graphics.fill(x - 3, y - 3, x + PANEL_WIDTH, y + 13, BACKGROUND);
            graphics.text(font, Component.translatable("hud.chesspvp.no_piece").getString(), x, y, GREY);
            return;
        }

        long now = mc.level.getGameTime();
        WeaponType weapon = Weapons.of(player.getMainHandItem());
        Perk perk = PerkTable.get(piece, weapon);

        graphics.fill(x - 3, y - 3, x + PANEL_WIDTH, y + 13 + 2 * 18 + 11, BACKGROUND);

        String title = piece.symbol() + " " + Component.translatable(LangKeys.piece(piece)).getString();
        if (piece == Piece.PAWN) {
            title += "  " + Component.translatable("hud.chesspvp.captures", data.kills()).getString();
        }
        graphics.text(font, title, x, y, piece.argb());

        int row = y + 13;
        for (int slot = 0; slot < 2; slot++) {
            Ability ability = piece.ability(slot);
            int remaining = Cooldowns.remaining(data.cooldownEnd(slot), now);
            String name = (slot + 1) + "  " + Component.translatable(LangKeys.abilityName(ability)).getString();
            graphics.text(font, name, x, row, remaining > 0 ? GREY : 0xFFFFFFFF);

            String status = remaining > 0
                    ? Cooldowns.secondsCeil(remaining) + "s"
                    : Component.translatable("hud.chesspvp.ready").getString();
            graphics.text(font, status, x + PANEL_WIDTH - 40, row, remaining > 0 ? GREY : piece.argb());

            int barLeft = x;
            int barRight = x + PANEL_WIDTH - 8;
            graphics.fill(barLeft, row + 10, barRight, row + 13, BAR_BACKGROUND);
            double done = remaining <= 0 ? 1.0 : 1.0 - Math.min(1.0, remaining / (double) ability.cooldownTicks());
            int filled = (int) Math.round((barRight - barLeft) * done);
            if (filled > 0) {
                graphics.fill(barLeft, row + 10, barLeft + filled, row + 13, remaining > 0 ? BAR_COOLING : piece.argb());
            }
            row += 18;
        }

        String perkText = perk == null
                ? Component.translatable("hud.chesspvp.perk_none").getString()
                : Component.translatable("hud.chesspvp.perk", Component.translatable(LangKeys.perk(perk))).getString();
        graphics.text(font, perkText, x, row, perk == null ? 0xFF777777 : 0xFFFFD84D);
    }
}
