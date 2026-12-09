package com.chesspvp.mc;

import com.chesspvp.core.Ability;
import com.chesspvp.core.EffectSpec;
import com.chesspvp.core.LangKeys;
import com.chesspvp.core.Passive;
import com.chesspvp.core.Perk;
import com.chesspvp.core.PerkTable;
import com.chesspvp.core.Piece;
import com.chesspvp.core.WeaponType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Builds the text shown in chat, tooltips and the HUD. All wording lives in the language files. */
public final class Texts {
    private Texts() {}

    public static ChatFormatting color(Piece piece) {
        return switch (piece) {
            case PAWN -> ChatFormatting.WHITE;
            case KNIGHT -> ChatFormatting.AQUA;
            case BISHOP -> ChatFormatting.LIGHT_PURPLE;
            case ROOK -> ChatFormatting.GOLD;
            case QUEEN -> ChatFormatting.RED;
            case KING -> ChatFormatting.YELLOW;
        };
    }

    public static MutableComponent pieceName(Piece piece) {
        return Component.translatable(LangKeys.piece(piece));
    }

    /** "(symbol) Name" in the piece's colour. */
    public static MutableComponent pieceTag(Piece piece) {
        return Component.literal(piece.symbol() + " ").append(pieceName(piece)).withStyle(color(piece));
    }

    public static MutableComponent abilityName(Ability ability) {
        return Component.translatable(LangKeys.abilityName(ability));
    }

    public static MutableComponent perkName(Perk perk) {
        return Component.translatable(LangKeys.perk(perk));
    }

    public static MutableComponent weaponName(WeaponType weapon) {
        return Component.translatable(LangKeys.weapon(weapon));
    }

    // ------------------------------------------------------------ perk detail

    /** The numbers of a perk as short lines, e.g. "+1.5 hearts damage per hit". */
    public static List<Component> perkStats(Perk perk) {
        List<Component> lines = new ArrayList<>();
        if (perk.bonusDamage() > 0) {
            lines.add(Component.translatable("perk.chesspvp.stat.damage", number(perk.bonusDamage() / 2.0)));
        }
        if (perk.lifesteal() > 0) {
            lines.add(Component.translatable("perk.chesspvp.stat.lifesteal", percent(perk.lifesteal())));
        }
        if (perk.targetEffect() != null) {
            lines.add(effectLine("perk.chesspvp.stat.on_hit", perk.targetEffect()));
        }
        if (perk.selfEffect() != null) {
            lines.add(effectLine("perk.chesspvp.stat.on_hit_self", perk.selfEffect()));
        }
        if (perk.cooldownReduction() > 0) {
            lines.add(Component.translatable("perk.chesspvp.stat.cooldown", percent(perk.cooldownReduction())));
        }
        for (Passive passive : perk.passives()) {
            lines.add(Component.translatable("perk.chesspvp.stat.passive",
                    Component.translatable(passive.kind().vanillaLangKey()), roman(passive.amplifier() + 1)));
        }
        return lines;
    }

    private static Component effectLine(String key, EffectSpec spec) {
        return Component.translatable(key, Component.translatable(spec.kind().vanillaLangKey()),
                roman(spec.amplifier() + 1), number(spec.durationTicks() / 20.0));
    }

    private static String number(double v) {
        String s = String.format(Locale.ROOT, "%.2f", v);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return s;
    }

    private static String percent(double fraction) {
        return String.valueOf(Math.round(fraction * 100.0));
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }

    // ------------------------------------------------------------- full sheet

    /** The piece sheet shown by /chess info and the info key. */
    public static List<Component> pieceSheet(Piece piece) {
        List<Component> out = new ArrayList<>();
        out.add(Component.literal("=== ").withStyle(ChatFormatting.DARK_GRAY)
                .append(pieceTag(piece).withStyle(ChatFormatting.BOLD))
                .append(Component.literal(" ===").withStyle(ChatFormatting.DARK_GRAY)));
        out.add(Component.translatable(LangKeys.pieceDesc(piece)).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        out.add(Component.translatable("msg.chesspvp.sheet.passive").withStyle(ChatFormatting.GREEN)
                .append(Component.translatable(LangKeys.piecePassive(piece)).withStyle(ChatFormatting.WHITE)));
        for (int slot = 0; slot < 2; slot++) {
            Ability ability = piece.ability(slot);
            out.add(Component.translatable("msg.chesspvp.sheet.ability", slot + 1).withStyle(ChatFormatting.GOLD)
                    .append(abilityName(ability).withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(" (" + (ability.cooldownTicks() / 20) + "s)").withStyle(ChatFormatting.DARK_GRAY)));
            out.add(Component.literal("   ").append(Component.translatable(LangKeys.abilityDesc(ability)).withStyle(ChatFormatting.GRAY)));
        }
        out.add(Component.translatable("msg.chesspvp.sheet.perks").withStyle(ChatFormatting.AQUA));
        for (Map.Entry<WeaponType, Perk> entry : PerkTable.forPiece(piece).entrySet()) {
            Perk perk = entry.getValue();
            MutableComponent line = Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY)
                    .append(weaponName(entry.getKey()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(perkName(perk).withStyle(ChatFormatting.YELLOW));
            out.add(line);
            List<Component> stats = perkStats(perk);
            if (!stats.isEmpty()) {
                MutableComponent joined = Component.literal("     ").withStyle(ChatFormatting.GRAY);
                for (int i = 0; i < stats.size(); i++) {
                    if (i > 0) joined.append(Component.literal(", "));
                    joined.append(stats.get(i));
                }
                out.add(joined);
            }
        }
        return out;
    }

    /** One line per piece for /chess list. */
    public static List<Component> pieceOverview() {
        List<Component> out = new ArrayList<>();
        out.add(Component.translatable("msg.chesspvp.list.header").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (Piece piece : Piece.values()) {
            out.add(pieceTag(piece)
                    .append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(abilityName(piece.ability(0)).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(" / ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(abilityName(piece.ability(1)).withStyle(ChatFormatting.GRAY)));
        }
        out.add(Component.translatable("msg.chesspvp.list.footer").withStyle(ChatFormatting.DARK_GRAY));
        return out;
    }
}
