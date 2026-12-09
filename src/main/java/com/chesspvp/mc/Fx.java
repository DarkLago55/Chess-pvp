package com.chesspvp.mc;

import com.chesspvp.core.EffectKind;
import com.chesspvp.core.EffectSpec;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * The only place that touches status effects, sounds, particles and messages.
 * Sounds and particles are looked up by their vanilla id; if an id does not exist
 * in a future version the effect is silently skipped instead of crashing.
 */
public final class Fx {
    private static final Map<String, ParticleOptions> PARTICLE_CACHE = new HashMap<>();

    private Fx() {}

    // ---------------------------------------------------------------- effects

    public static Holder<MobEffect> effect(EffectKind kind) {
        return switch (kind) {
            case SPEED -> MobEffects.SPEED;
            case SLOWNESS -> MobEffects.SLOWNESS;
            case HASTE -> MobEffects.HASTE;
            case STRENGTH -> MobEffects.STRENGTH;
            case JUMP_BOOST -> MobEffects.JUMP_BOOST;
            case REGENERATION -> MobEffects.REGENERATION;
            case RESISTANCE -> MobEffects.RESISTANCE;
            case ABSORPTION -> MobEffects.ABSORPTION;
            case GLOWING -> MobEffects.GLOWING;
            case WEAKNESS -> MobEffects.WEAKNESS;
            case SLOW_FALLING -> MobEffects.SLOW_FALLING;
        };
    }

    /** Gives a visible effect (particles and icon) for the given time. */
    public static void apply(LivingEntity target, EffectKind kind, int amplifier, int ticks) {
        target.addEffect(new MobEffectInstance(effect(kind), ticks, amplifier, false, true, true));
    }

    public static void apply(LivingEntity target, EffectSpec spec) {
        apply(target, spec.kind(), spec.amplifier(), spec.durationTicks());
    }

    /** Gives an effect without particles (used for passives and perks). */
    public static void applyQuiet(LivingEntity target, EffectKind kind, int amplifier, int ticks) {
        target.addEffect(new MobEffectInstance(effect(kind), ticks, amplifier, true, false, true));
    }

    /** Removes the usual debuffs (used by Sanctify). */
    public static void cleanse(LivingEntity target) {
        target.removeEffect(MobEffects.POISON);
        target.removeEffect(MobEffects.BLINDNESS);
        target.removeEffect(MobEffects.WEAKNESS);
        target.removeEffect(MobEffects.SLOWNESS);
    }

    // ----------------------------------------------------------------- sounds

    /** Plays a vanilla sound by id, e.g. "entity.enderman.teleport". */
    public static void sound(ServerLevel level, double x, double y, double z, String id, float volume, float pitch) {
        BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.withDefaultNamespace(id))
                .ifPresent(event -> level.playSound(null, x, y, z, event, SoundSource.PLAYERS, volume, pitch));
    }

    public static void sound(ServerPlayer at, String id, float volume, float pitch) {
        sound((ServerLevel) at.level(), at.getX(), at.getY(), at.getZ(), id, volume, pitch);
    }

    // -------------------------------------------------------------- particles

    /** Spawns a vanilla particle by id, e.g. "crit" or "end_rod". */
    public static void particles(ServerLevel level, String id, double x, double y, double z, int count, double spread, double speed) {
        ParticleOptions options = PARTICLE_CACHE.get(id);
        if (options == null) {
            ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getOptional(Identifier.withDefaultNamespace(id)).orElse(null);
            if (type instanceof ParticleOptions found) {
                options = found;
                PARTICLE_CACHE.put(id, found);
            } else {
                return;
            }
        }
        level.sendParticles(options, x, y, z, count, spread, spread, spread, speed);
    }

    /** Particles around an entity's body. */
    public static void burst(ServerPlayer at, String id, int count, double spread, double speed) {
        particles((ServerLevel) at.level(), id, at.getX(), at.getY() + 1.0, at.getZ(), count, spread, speed);
    }

    // --------------------------------------------------------------- messages

    public static void actionbar(ServerPlayer player, Component message) {
        player.sendOverlayMessage(message);
    }

    public static void chat(ServerPlayer player, Component message) {
        player.sendSystemMessage(message);
    }

    public static void broadcast(MinecraftServer server, Component message) {
        server.getPlayerList().broadcastSystemMessage(message, false);
    }
}
