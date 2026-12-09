package com.chesspvp.mc;

import com.chesspvp.core.Combat;
import com.chesspvp.core.Cooldowns;
import com.chesspvp.core.Piece;
import com.chesspvp.core.Promotion;
import com.chesspvp.core.Reroll;
import com.chesspvp.core.Rules;
import com.chesspvp.mc.payload.AbilityKeyPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Server-side rules of the game: who has which piece, rerolls, captures, promotion. */
public final class ChessManager {
    /** Ticks without fighting before "out of combat" passives switch on again. */
    public static final int COMBAT_TICKS = 100;
    /** A kill counts for the last player who hurt the victim within this many ticks. */
    private static final int ASSIST_TICKS = 200;
    private static final Random RNG = new Random();
    private static final Map<UUID, PlayerState> RUNTIME = new HashMap<>();

    private ChessManager() {}

    /** A running dash that hurts everyone it runs into (rook and queen charges). */
    public static final class Charge {
        public int ticksLeft;
        public double dirX;
        public double dirZ;
        public float damage;
        public double push;
        public double pushUp;
        public double radius;
        public final Set<UUID> alreadyHit = new HashSet<>();
    }

    /** Short-lived state that is not worth saving. */
    public static final class PlayerState {
        public long lastCombat = Long.MIN_VALUE / 2;
        public long enPassantUntil;
        public Charge charge;
        public UUID lastAttacker;
        public long lastAttackerTick;

        void resetAbilityState() {
            enPassantUntil = 0;
            charge = null;
        }
    }

    // ------------------------------------------------------------ small access

    public static PlayerState rt(ServerPlayer player) {
        return RUNTIME.computeIfAbsent(player.getUUID(), id -> new PlayerState());
    }

    public static PlayerState peek(ServerPlayer player) {
        return RUNTIME.get(player.getUUID());
    }

    public static void forget(UUID id) {
        RUNTIME.remove(id);
    }

    public static ChessData data(ServerPlayer player) {
        return player.getAttachedOrElse(ModAttachments.CHESS, ChessData.EMPTY);
    }

    public static void save(ServerPlayer player, ChessData data) {
        player.setAttached(ModAttachments.CHESS, data);
    }

    /** The player's piece, or null if they have none yet. */
    public static Piece piece(ServerPlayer player) {
        return data(player).piece();
    }

    public static long now(ServerPlayer player) {
        return ((ServerLevel) player.level()).getGameTime();
    }

    public static Rules rules() {
        return ConfigIO.rules();
    }

    // ------------------------------------------------------------------ combat

    public static void markCombat(ServerPlayer player) {
        rt(player).lastCombat = now(player);
    }

    public static boolean inCombat(ServerPlayer player, PlayerState runtime) {
        return now(player) - runtime.lastCombat < COMBAT_TICKS;
    }

    /** Remembers who hurt whom so a kill by an ability or perk still counts as a capture. */
    public static void recordHit(ServerPlayer attacker, LivingEntity victim) {
        markCombat(attacker);
        if (victim instanceof ServerPlayer victimPlayer && victimPlayer != attacker) {
            PlayerState r = rt(victimPlayer);
            r.lastAttacker = attacker.getUUID();
            r.lastAttackerTick = now(victimPlayer);
            markCombat(victimPlayer);
        }
    }

    /** Magic-type damage that works through armor; used by all abilities. */
    public static void abilityDamage(ServerPlayer attacker, LivingEntity victim, double amount) {
        float dmg = (float) (amount * rules().damageMultiplier);
        if (dmg <= 0f || !victim.isAlive()) return;
        recordHit(attacker, victim);
        ServerLevel level = (ServerLevel) victim.level();
        boolean hurt = victim.hurtServer(level, level.damageSources().magic(), dmg);
        if (!hurt) {
            // the victim is inside its invulnerability frames: still land the hit
            trueDamage(victim, dmg);
        }
    }

    /**
     * Damage that ignores armor and invulnerability frames (used for weapon-perk bonus damage).
     * Kills go through the normal death logic.
     */
    public static void trueDamage(LivingEntity victim, float amount) {
        if (amount <= 0f || !victim.isAlive()) return;
        if (victim instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        float hp = victim.getHealth();
        if (amount >= hp) {
            ServerLevel level = (ServerLevel) victim.level();
            victim.hurtServer(level, level.damageSources().magic(), hp + 1024f);
        } else {
            victim.setHealth(hp - amount);
        }
    }

    // -------------------------------------------------------- lifecycle events

    public static void onJoin(ServerPlayer player) {
        if (piece(player) == null && rules().assignOnFirstJoin) {
            setPiece(player, randomPiece(null, true), true);
        }
    }

    public static void onRespawn(ServerPlayer player, boolean alive) {
        PlayerState r = rt(player);
        r.resetAbilityState();
        r.lastAttacker = null;
        if (alive) {
            return; // came back from the End, nothing changed
        }
        ChessData cleared = data(player).withCooldownsCleared();
        save(player, cleared);
        if (rules().rerollOnDeath) {
            setPiece(player, randomPiece(cleared.piece(), true), true);
        }
    }

    public static void serverTick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            PlayerState r = rt(player);
            AbilityExecutor.tickCharge(player, r);
            if (player.tickCount % 10 == 0) {
                PerkEngine.tickPassives(player, r);
            }
        }
    }

    public static void afterDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer victim)) return;
        ServerPlayer killer = null;
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer sp && sp != victim) {
            killer = sp;
        } else {
            PlayerState r = RUNTIME.get(victim.getUUID());
            if (r != null && r.lastAttacker != null && now(victim) - r.lastAttackerTick <= ASSIST_TICKS) {
                MinecraftServer server = ((ServerLevel) victim.level()).getServer();
                for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
                    if (candidate.getUUID().equals(r.lastAttacker) && candidate != victim) {
                        killer = candidate;
                        break;
                    }
                }
            }
        }
        PlayerState vr = RUNTIME.get(victim.getUUID());
        if (vr != null) vr.resetAbilityState();
        if (killer != null) {
            onCapture(killer, victim);
        }
    }

    private static void onCapture(ServerPlayer killer, ServerPlayer victim) {
        Rules rules = rules();
        Piece victimPiece = piece(victim);
        Piece killerPiece = piece(killer);
        MinecraftServer server = ((ServerLevel) killer.level()).getServer();

        if (rules.chatFeedback) {
            Component victimName = victimPiece == null ? Component.translatable("msg.chesspvp.no_piece_short")
                    : Texts.pieceTag(victimPiece);
            Fx.broadcast(server, Component.translatable("msg.chesspvp.capture", killer.getName(), victim.getName(), victimName)
                    .withStyle(ChatFormatting.GRAY));
        }
        if (victimPiece == Piece.KING) {
            Fx.broadcast(server, Component.translatable("msg.chesspvp.checkmate", killer.getName(), victim.getName())
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            Fx.sound(killer, "ui.toast.challenge_complete", 1.0f, 1.0f);
        }
        if (rules.captureRewards) {
            float reward = (float) Combat.captureReward(victimPiece);
            killer.setAbsorptionAmount(Math.min(20f, killer.getAbsorptionAmount() + reward));
            Fx.burst(killer, "happy_villager", 12, 0.5, 0.0);
            Fx.sound(killer, "entity.experience_orb.pickup", 1.0f, 0.8f);
        }
        if (killerPiece != null) {
            ChessData d = data(killer).withKills(data(killer).kills() + 1);
            save(killer, d);
            if (Promotion.shouldPromote(killerPiece, d.kills(), rules.promotionKills, rules.enablePromotion)) {
                Piece promoted = Promotion.roll(RNG);
                setPiece(killer, promoted, false);
                Fx.broadcast(server, Component.translatable("msg.chesspvp.promoted", killer.getName(), Texts.pieceTag(promoted))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                Fx.sound(killer, "entity.player.levelup", 1.0f, 1.0f);
                Fx.burst(killer, "totem_of_undying", 30, 0.6, 0.3);
            }
        }
    }

    // ------------------------------------------------------------------ pieces

    public static Piece randomPiece(Piece current, boolean allowSame) {
        return Reroll.roll(current, RNG, rules().rerollWeights, allowSame);
    }

    public static void setPiece(ServerPlayer player, Piece piece, boolean announce) {
        Piece old = piece(player);
        save(player, data(player).withPiece(piece));
        rt(player).resetAbilityState();
        if (old != piece) {
            PerkEngine.clearPassives(player);
        }
        if (announce) {
            Fx.actionbar(player, Component.translatable("msg.chesspvp.assigned", Texts.pieceTag(piece)));
            Fx.chat(player, Component.translatable("msg.chesspvp.assigned", Texts.pieceTag(piece)).withStyle(ChatFormatting.GRAY));
            Fx.sound(player, "block.enchantment_table.use", 1.0f, 1.2f);
            Fx.burst(player, "enchant", 40, 0.6, 0.5);
        }
    }

    /** Checks the "change piece" cooldown shared by the Chaos Die and piece tokens. */
    private static boolean changeAllowed(ServerPlayer player) {
        int remaining = Cooldowns.remaining(data(player).rerollEnd(), now(player));
        if (remaining > 0) {
            Fx.actionbar(player, Component.translatable("msg.chesspvp.change_cooldown", Cooldowns.secondsCeil(remaining))
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        return true;
    }

    private static void startChangeCooldown(ServerPlayer player) {
        long end = now(player) + rules().rerollCooldownSeconds * 20L;
        save(player, data(player).withRerollEnd(end));
    }

    /** Right-click with a Chaos Die. @return true if the die was used */
    public static boolean rerollWithDie(ServerPlayer player, ItemStack die) {
        if (!changeAllowed(player)) return false;
        Piece next = randomPiece(piece(player), false);
        setPiece(player, next, true);
        startChangeCooldown(player);
        if (!player.isCreative()) {
            die.shrink(1);
        }
        return true;
    }

    /** Right-click with a piece token. @return true if the token was used */
    public static boolean useToken(ServerPlayer player, ItemStack token, Piece target) {
        if (piece(player) == target) {
            Fx.actionbar(player, Component.translatable("msg.chesspvp.already", Texts.pieceTag(target)).withStyle(ChatFormatting.RED));
            return false;
        }
        if (!changeAllowed(player)) return false;
        setPiece(player, target, true);
        startChangeCooldown(player);
        if (!player.isCreative()) {
            token.shrink(1);
        }
        return true;
    }

    /** The reroll key: uses a Chaos Die from anywhere in the inventory. */
    public static void rerollFromInventory(ServerPlayer player) {
        ItemStack die = findDie(player);
        if (die == null) {
            Fx.actionbar(player, Component.translatable("msg.chesspvp.no_die").withStyle(ChatFormatting.RED));
            return;
        }
        rerollWithDie(player, die);
    }

    private static ItemStack findDie(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.is(ModItems.CHAOS_DIE)) return main;
        ItemStack off = player.getOffhandItem();
        if (off.is(ModItems.CHAOS_DIE)) return off;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.CHAOS_DIE)) return stack;
        }
        return null;
    }

    // -------------------------------------------------------------------- keys

    public static void onKey(ServerPlayer player, int action) {
        switch (action) {
            case AbilityKeyPayload.ABILITY_1 -> AbilityExecutor.use(player, 0);
            case AbilityKeyPayload.ABILITY_2 -> AbilityExecutor.use(player, 1);
            case AbilityKeyPayload.REROLL -> rerollFromInventory(player);
            case AbilityKeyPayload.INFO -> sendInfo(player);
            default -> {
            }
        }
    }

    public static void sendInfo(ServerPlayer player) {
        Piece piece = piece(player);
        if (piece == null) {
            Fx.chat(player, Component.translatable("msg.chesspvp.no_piece").withStyle(ChatFormatting.RED));
            return;
        }
        for (Component line : Texts.pieceSheet(piece)) {
            Fx.chat(player, line);
        }
    }

    /** Used by the commands: set a piece without cooldown or item. */
    public static void adminSet(ServerPlayer player, Piece piece) {
        setPiece(player, piece, true);
    }

    public static void adminReroll(ServerPlayer player) {
        setPiece(player, randomPiece(piece(player), false), true);
    }

    public static void adminResetCooldowns(ServerPlayer player) {
        save(player, data(player).withCooldownsCleared());
    }
}
