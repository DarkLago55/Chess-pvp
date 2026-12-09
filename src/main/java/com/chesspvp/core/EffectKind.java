package com.chesspvp.core;

/**
 * Minecraft-independent names for the status effects this mod hands out.
 * The Minecraft side maps these to real effects (see Fx.effect).
 */
public enum EffectKind {
    SPEED,
    SLOWNESS,
    HASTE,
    STRENGTH,
    JUMP_BOOST,
    REGENERATION,
    RESISTANCE,
    ABSORPTION,
    GLOWING,
    WEAKNESS,
    SLOW_FALLING;

    /** Language key of the vanilla effect name, e.g. effect.minecraft.speed */
    public String vanillaLangKey() {
        return "effect.minecraft." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
