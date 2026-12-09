package com.chesspvp.core;

/**
 * An effect that is kept up permanently while its condition holds.
 *
 * @param outOfCombatOnly only active when the player has not fought for a few seconds
 * @param sneakOnly       only active while the player is sneaking
 */
public record Passive(EffectKind kind, int amplifier, boolean outOfCombatOnly, boolean sneakOnly) {
    public Passive {
        if (kind == null) throw new IllegalArgumentException("kind");
        if (amplifier < 0) throw new IllegalArgumentException("amplifier < 0");
    }

    public static Passive always(EffectKind kind, int amplifier) {
        return new Passive(kind, amplifier, false, false);
    }

    public static Passive outOfCombat(EffectKind kind, int amplifier) {
        return new Passive(kind, amplifier, true, false);
    }

    public static Passive whileSneaking(EffectKind kind, int amplifier) {
        return new Passive(kind, amplifier, false, true);
    }
}
