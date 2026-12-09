package com.chesspvp.mc;

import com.chesspvp.core.Ability;
import com.chesspvp.core.Aim;
import com.chesspvp.core.Cooldowns;
import com.chesspvp.core.EffectKind;
import com.chesspvp.core.Perk;
import com.chesspvp.core.Piece;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The twelve piece abilities. Everything here runs on the server; movement is sent to clients as dashes. */
public final class AbilityExecutor {
    private AbilityExecutor() {}

    /** Handles a press of ability key 1 (slot 0) or 2 (slot 1). */
    public static void use(ServerPlayer player, int slot) {
        if (!player.isAlive() || player.isSpectator()) return;
        Piece piece = ChessManager.piece(player);
        if (piece == null) {
            Fx.actionbar(player, Component.translatable("msg.chesspvp.no_piece").withStyle(ChatFormatting.RED));
            return;
        }
        Ability ability = piece.ability(slot);
        long now = ChessManager.now(player);
        int remaining = Cooldowns.remaining(ChessManager.data(player).cooldownEnd(slot), now);
        if (remaining > 0) {
            Fx.actionbar(player, Component.translatable("msg.chesspvp.cooldown",
                    Texts.abilityName(ability), Cooldowns.secondsCeil(remaining)).withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!run(player, ability)) return;

        Perk perk = PerkEngine.perkFor(player, piece);
        double reduction = perk == null ? 0.0 : perk.cooldownReduction();
        int cooldown = Cooldowns.effective(ability.cooldownTicks(), ChessManager.rules().cooldownMultiplier, reduction);
        ChessManager.save(player, ChessManager.data(player).withCooldown(slot, now + cooldown));
        Fx.actionbar(player, Texts.abilityName(ability).withStyle(Texts.color(piece)));
    }

    /** @return true if the ability was actually used (and its cooldown should start) */
    private static boolean run(ServerPlayer p, Ability ability) {
        return switch (ability.id()) {
            case "pawn_advance" -> pawnAdvance(p);
            case "pawn_en_passant" -> pawnEnPassant(p);
            case "knight_leap" -> knightLeap(p);
            case "knight_fork" -> knightFork(p);
            case "bishop_diagonal" -> bishopDiagonal(p);
            case "bishop_sanctify" -> bishopSanctify(p);
            case "rook_fortress" -> rookFortress(p);
            case "rook_charge" -> rookCharge(p);
            case "queen_charge" -> queenCharge(p);
            case "queen_dominion" -> queenDominion(p);
            case "king_decree" -> kingDecree(p);
            case "king_step" -> kingStep(p);
            default -> false;
        };
    }

    // ------------------------------------------------------------------- pawn

    private static boolean pawnAdvance(ServerPlayer p) {
        double[] d = Aim.horizontal(p.getYRot());
        Net.dash(p, d[0] * 0.95, 0.12, d[2] * 0.95, 4);
        Fx.apply(p, EffectKind.SPEED, 1, 60);
        Fx.sound(p, "entity.player.attack.sweep", 0.8f, 1.4f);
        Fx.burst(p, "cloud", 10, 0.3, 0.02);
        return true;
    }

    private static boolean pawnEnPassant(ServerPlayer p) {
        ChessManager.rt(p).enPassantUntil = ChessManager.now(p) + 40;
        Fx.sound(p, "item.shield.block", 1.0f, 1.2f);
        Fx.burst(p, "crit", 15, 0.5, 0.1);
        return true;
    }

    // ----------------------------------------------------------------- knight

    private static boolean knightLeap(ServerPlayer p) {
        double[] d = Aim.horizontal(p.getYRot());
        Net.dash(p, d[0] * 0.85, 0.62, d[2] * 0.85, 5);
        Fx.applyQuiet(p, EffectKind.SLOW_FALLING, 0, 80);
        Fx.sound(p, "entity.horse.jump", 1.0f, 1.0f);
        Fx.burst(p, "cloud", 12, 0.3, 0.05);
        return true;
    }

    /** Hits the two nearest enemies in front of the knight at the same time. */
    private static boolean knightFork(ServerPlayer p) {
        double[] look = Aim.look(p.getYRot(), p.getXRot());
        List<ServerPlayer> targets = new ArrayList<>();
        for (ServerPlayer o : enemies(p, 7.0)) {
            double dx = o.getX() - p.getX();
            double dy = (o.getY() + 1.0) - p.getEyeY();
            double dz = o.getZ() - p.getZ();
            if (Aim.inCone(look, dx, dy, dz, 0.35)) targets.add(o);
        }
        if (targets.isEmpty()) {
            Fx.actionbar(p, Component.translatable("msg.chesspvp.no_target").withStyle(ChatFormatting.RED));
            return false;
        }
        targets.sort(Comparator.comparingDouble(o -> p.distanceToSqr(o.getX(), o.getY(), o.getZ())));
        for (int i = 0; i < Math.min(2, targets.size()); i++) {
            ServerPlayer o = targets.get(i);
            ChessManager.abilityDamage(p, o, 5.0);
            Fx.apply(o, EffectKind.SLOWNESS, 1, 60);
            Fx.apply(o, EffectKind.GLOWING, 0, 80);
            Fx.burst(o, "crit", 20, 0.4, 0.2);
        }
        Fx.sound(p, "entity.player.attack.strong", 1.0f, 0.9f);
        return true;
    }

    // ----------------------------------------------------------------- bishop

    private static boolean bishopDiagonal(ServerPlayer p) {
        double[] d = Aim.snapDiagonal(p.getYRot());
        Net.dash(p, d[0] * 1.15, 0.15, d[2] * 1.15, 4);
        Fx.sound(p, "entity.enderman.teleport", 0.7f, 1.6f);
        Fx.burst(p, "end_rod", 15, 0.3, 0.05);
        return true;
    }

    /** Heals the bishop and allies (same scoreboard team) nearby and removes debuffs. */
    private static boolean bishopSanctify(ServerPlayer p) {
        heal(p, 8f);
        Fx.cleanse(p);
        Fx.burst(p, "happy_villager", 30, 1.0, 0.0);
        for (ServerPlayer ally : allies(p, 8.0)) {
            heal(ally, 8f);
            Fx.cleanse(ally);
            Fx.burst(ally, "happy_villager", 20, 0.8, 0.0);
        }
        Fx.sound(p, "block.beacon.activate", 1.0f, 1.5f);
        return true;
    }

    // ------------------------------------------------------------------- rook

    private static boolean rookFortress(ServerPlayer p) {
        Fx.apply(p, EffectKind.RESISTANCE, 2, 100);
        Fx.apply(p, EffectKind.SLOWNESS, 2, 100);
        Fx.apply(p, EffectKind.ABSORPTION, 1, 200);
        Fx.sound(p, "block.anvil.land", 1.0f, 0.7f);
        Fx.burst(p, "crit", 30, 0.8, 0.1);
        return true;
    }

    private static boolean rookCharge(ServerPlayer p) {
        double[] d = Aim.snapCardinal(p.getYRot());
        Net.dash(p, d[0], 0.1, d[2], 8);
        startCharge(p, d, 8, 5f, 1.0, 0.45, 1.7);
        Fx.sound(p, "entity.iron_golem.attack", 1.0f, 0.8f);
        Fx.burst(p, "cloud", 15, 0.4, 0.05);
        return true;
    }

    // ------------------------------------------------------------------ queen

    private static boolean queenCharge(ServerPlayer p) {
        double[] d = Aim.horizontal(p.getYRot());
        double[] look = Aim.look(p.getYRot(), p.getXRot());
        double up = Math.max(-0.1, Math.min(0.5, look[1] * 0.5));
        Net.dash(p, d[0] * 1.15, up, d[2] * 1.15, 6);
        startCharge(p, d, 6, 4f, 0.7, 0.3, 1.9);
        Fx.sound(p, "entity.player.attack.sweep", 1.0f, 0.7f);
        Fx.burst(p, "sweep_attack", 3, 0.5, 0.0);
        return true;
    }

    private static boolean queenDominion(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        for (ServerPlayer o : enemies(p, 7.0)) {
            ChessManager.abilityDamage(p, o, 6.0);
            double[] away = Aim.awayFrom(p.getX(), p.getZ(), o.getX(), o.getZ());
            Net.dash(o, away[0], 0.45, away[2], 3);
            Fx.apply(o, EffectKind.SLOWNESS, 0, 60);
            Fx.apply(o, EffectKind.GLOWING, 0, 100);
            Fx.burst(o, "crit", 20, 0.4, 0.2);
        }
        Fx.apply(p, EffectKind.RESISTANCE, 0, 80);
        Fx.particles(level, "explosion", p.getX(), p.getY() + 1.0, p.getZ(), 4, 2.5, 0.0);
        Fx.particles(level, "end_rod", p.getX(), p.getY() + 1.0, p.getZ(), 60, 3.0, 0.2);
        Fx.sound(p, "entity.generic.explode", 1.0f, 1.2f);
        return true;
    }

    // ------------------------------------------------------------------- king

    /** Strength and resistance for the king and allies in range, plus extra hearts for the king. */
    private static boolean kingDecree(ServerPlayer p) {
        buffRoyal(p);
        Fx.apply(p, EffectKind.ABSORPTION, 0, 240);
        for (ServerPlayer ally : allies(p, 10.0)) {
            buffRoyal(ally);
            Fx.burst(ally, "happy_villager", 15, 0.6, 0.0);
        }
        Fx.sound(p, "item.totem.use", 0.8f, 1.2f);
        Fx.burst(p, "totem_of_undying", 30, 0.7, 0.3);
        return true;
    }

    private static void buffRoyal(ServerPlayer target) {
        Fx.apply(target, EffectKind.STRENGTH, 0, 160);
        Fx.apply(target, EffectKind.RESISTANCE, 0, 160);
    }

    private static boolean kingStep(ServerPlayer p) {
        double[] d = Aim.horizontal(p.getYRot());
        Net.dash(p, d[0] * 0.9, 0.05, d[2] * 0.9, 3);
        Fx.apply(p, EffectKind.RESISTANCE, 3, 30);
        Fx.sound(p, "entity.player.attack.knockback", 1.0f, 1.0f);
        Fx.burst(p, "cloud", 10, 0.3, 0.02);
        return true;
    }

    // ---------------------------------------------------------------- charges

    private static void startCharge(ServerPlayer p, double[] dir, int ticks, float damage, double push, double pushUp, double radius) {
        ChessManager.Charge c = new ChessManager.Charge();
        c.ticksLeft = ticks;
        c.dirX = dir[0];
        c.dirZ = dir[2];
        c.damage = damage;
        c.push = push;
        c.pushUp = pushUp;
        c.radius = radius;
        ChessManager.rt(p).charge = c;
    }

    /** Called every server tick: a charging piece damages and shoves everyone it runs into (once each). */
    public static void tickCharge(ServerPlayer p, ChessManager.PlayerState state) {
        ChessManager.Charge c = state.charge;
        if (c == null) return;
        ServerLevel level = (ServerLevel) p.level();
        double r2 = c.radius * c.radius;
        for (ServerPlayer o : level.players()) {
            if (o == p || !o.isAlive() || o.isSpectator() || c.alreadyHit.contains(o.getUUID()) || p.isAlliedTo(o)) continue;
            double dx = o.getX() - p.getX();
            double dz = o.getZ() - p.getZ();
            double dy = o.getY() - p.getY();
            if (dx * dx + dz * dz > r2 || Math.abs(dy) > 2.0) continue;
            c.alreadyHit.add(o.getUUID());
            ChessManager.abilityDamage(p, o, c.damage);
            Net.dash(o, c.dirX * c.push, c.pushUp, c.dirZ * c.push, 3);
            Fx.burst(o, "crit", 15, 0.4, 0.2);
            Fx.sound(o, "entity.player.attack.knockback", 1.0f, 0.9f);
        }
        c.ticksLeft--;
        if (c.ticksLeft <= 0) {
            state.charge = null;
        }
    }

    // ---------------------------------------------------------------- helpers

    private static void heal(ServerPlayer target, float amount) {
        target.setHealth(Math.min(target.getMaxHealth(), target.getHealth() + amount));
    }

    /** Other living players within range who are not on the user's scoreboard team. */
    private static List<ServerPlayer> enemies(ServerPlayer p, double radius) {
        List<ServerPlayer> out = new ArrayList<>();
        double r2 = radius * radius;
        for (ServerPlayer o : ((ServerLevel) p.level()).players()) {
            if (o == p || !o.isAlive() || o.isSpectator() || p.isAlliedTo(o)) continue;
            if (p.distanceToSqr(o.getX(), o.getY(), o.getZ()) <= r2) out.add(o);
        }
        return out;
    }

    /** Other living players within range who are on the user's scoreboard team. */
    private static List<ServerPlayer> allies(ServerPlayer p, double radius) {
        List<ServerPlayer> out = new ArrayList<>();
        double r2 = radius * radius;
        for (ServerPlayer o : ((ServerLevel) p.level()).players()) {
            if (o == p || !o.isAlive() || o.isSpectator() || !p.isAlliedTo(o)) continue;
            if (p.distanceToSqr(o.getX(), o.getY(), o.getZ()) <= r2) out.add(o);
        }
        return out;
    }
}
