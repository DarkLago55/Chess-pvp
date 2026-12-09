package com.chesspvp.mc;

import com.chesspvp.core.Aim;
import com.chesspvp.core.Combat;
import com.chesspvp.core.EffectKind;
import com.chesspvp.core.Passive;
import com.chesspvp.core.Perk;
import com.chesspvp.core.PerkTable;
import com.chesspvp.core.Piece;
import com.chesspvp.core.Rules;
import com.chesspvp.core.WeaponType;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Passive bonuses, weapon perks and the pawn's counter-attack. */
public final class PerkEngine {
    private static final Set<EffectKind> PASSIVE_KINDS = EnumSet.noneOf(EffectKind.class);

    static {
        for (Piece piece : Piece.values()) {
            for (Passive passive : piece.passives()) PASSIVE_KINDS.add(passive.kind());
        }
        for (Perk perk : PerkTable.all()) {
            for (Passive passive : perk.passives()) PASSIVE_KINDS.add(passive.kind());
        }
    }

    private PerkEngine() {}

    /** The perk of the piece for the item in the player's main hand, or null. */
    public static Perk perkFor(ServerPlayer player, Piece piece) {
        if (piece == null) return null;
        return PerkTable.get(piece, Weapons.of(player.getMainHandItem()));
    }

    // ----------------------------------------------------------------- passives

    /** Called every half second: keeps the piece's passives and the held weapon's passives running. */
    public static void tickPassives(ServerPlayer player, ChessManager.PlayerState state) {
        Piece piece = ChessManager.piece(player);
        if (piece == null) return;
        Rules rules = ChessManager.rules();
        boolean combat = ChessManager.inCombat(player, state);
        boolean sneaking = player.isShiftKeyDown();

        List<Passive> all = new ArrayList<>(piece.passives());
        Perk perk = perkFor(player, piece);
        if (perk != null) all.addAll(perk.passives());

        Map<EffectKind, Integer> wanted = new EnumMap<>(EffectKind.class);
        Set<EffectKind> conditional = EnumSet.noneOf(EffectKind.class);
        for (Passive passive : all) {
            boolean active = true;
            if (passive.outOfCombatOnly() && combat) active = false;
            if (passive.sneakOnly() && !sneaking) active = false;
            if (passive.kind() == EffectKind.GLOWING && piece == Piece.QUEEN && !rules.queenGlows) active = false;
            if (active) {
                wanted.merge(passive.kind(), passive.amplifier(), Math::max);
            } else {
                conditional.add(passive.kind());
            }
        }
        for (EffectKind kind : conditional) {
            if (!wanted.containsKey(kind)) removeOurs(player, kind);
        }
        for (Map.Entry<EffectKind, Integer> entry : wanted.entrySet()) {
            maintain(player, entry.getKey(), entry.getValue());
        }
    }

    /**
     * (Re)applies a passive only when it is missing or about to run out. Regeneration needs a long
     * duration because vanilla heals on fixed duration steps; the others use a short one so they
     * fade quickly when the weapon is put away.
     */
    private static void maintain(ServerPlayer player, EffectKind kind, int amplifier) {
        boolean regen = kind == EffectKind.REGENERATION;
        int duration = regen ? 100 : 30;
        int refreshBelow = regen ? 50 : 20;
        MobEffectInstance current = player.getEffect(Fx.effect(kind));
        if (current != null && current.getAmplifier() >= amplifier && current.getDuration() > refreshBelow) return;
        Fx.applyQuiet(player, kind, amplifier, duration);
    }

    private static void removeOurs(ServerPlayer player, EffectKind kind) {
        Holder<MobEffect> holder = Fx.effect(kind);
        MobEffectInstance current = player.getEffect(holder);
        if (current != null && current.isAmbient()) {
            player.removeEffect(holder);
        }
    }

    /** Called when the piece changes: drops quiet passive effects of the old piece. */
    public static void clearPassives(ServerPlayer player) {
        for (EffectKind kind : PASSIVE_KINDS) {
            removeOurs(player, kind);
        }
    }

    // -------------------------------------------------------------- damage hooks

    /** Fabric ALLOW_DAMAGE hook: the pawn's En Passant stance cancels the next hit and strikes back. */
    public static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer victim)) return true;
        ChessManager.PlayerState state = ChessManager.peek(victim);
        if (state == null || state.enPassantUntil <= 0) return true;
        if (ChessManager.now(victim) > state.enPassantUntil) {
            state.enPassantUntil = 0;
            return true;
        }
        Entity attacker = source.getEntity();
        if (attacker == null || attacker == victim) return true; // fall, fire, ... are not "captured"

        state.enPassantUntil = 0;
        Fx.sound(victim, "item.shield.block", 1.0f, 0.8f);
        Fx.sound(victim, "entity.player.attack.crit", 1.0f, 1.0f);
        Fx.burst(victim, "crit", 25, 0.6, 0.2);
        Fx.actionbar(victim, Component.translatable("msg.chesspvp.en_passant"));
        if (attacker instanceof ServerPlayer enemy) {
            ChessManager.abilityDamage(victim, enemy, 3.0);
            Fx.apply(enemy, EffectKind.SLOWNESS, 1, 60);
            double[] away = Aim.awayFrom(victim.getX(), victim.getZ(), enemy.getX(), enemy.getZ());
            Net.dash(enemy, away[0] * 0.9, 0.3, away[2] * 0.9, 3);
        }
        return false;
    }

    /** Fabric AFTER_DAMAGE hook: weapon perks, lifesteal, on-hit effects and the pawn's underdog bonus. */
    public static void afterDamage(LivingEntity victim, DamageSource source, float baseDamageTaken, float damageTaken, boolean blocked) {
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return;
        if (victim == attacker || blocked || damageTaken <= 0f) return;
        Piece piece = ChessManager.piece(attacker);
        if (piece == null) return;

        ChessManager.recordHit(attacker, victim);

        Entity direct = source.getDirectEntity();
        boolean projectile = direct != null && direct != attacker;
        WeaponType held = Weapons.of(attacker.getMainHandItem());
        Perk perk = PerkTable.get(piece, held);
        boolean perkApplies = perk != null && (!projectile || held.isRanged());

        double bonus = 0.0;
        if (perkApplies) {
            bonus += perk.bonusDamage();
        }
        if (victim instanceof ServerPlayer victimPlayer) {
            bonus += Combat.underdogBonus(piece, ChessManager.piece(victimPlayer));
        }
        bonus *= ChessManager.rules().damageMultiplier;

        if (perkApplies) {
            if (perk.lifesteal() > 0) {
                float healed = (float) (damageTaken * perk.lifesteal());
                attacker.setHealth(Math.min(attacker.getMaxHealth(), attacker.getHealth() + healed));
            }
            if (perk.targetEffect() != null) {
                Fx.apply(victim, perk.targetEffect());
            }
            if (perk.selfEffect() != null) {
                Fx.apply(attacker, perk.selfEffect());
            }
        }
        if (bonus > 0.0) {
            ChessManager.trueDamage(victim, (float) bonus);
        }
    }
}
