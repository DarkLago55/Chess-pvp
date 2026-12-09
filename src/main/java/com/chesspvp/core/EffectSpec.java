package com.chesspvp.core;

/** A timed status effect: kind, amplifier (0 = level I) and duration in ticks. */
public record EffectSpec(EffectKind kind, int amplifier, int durationTicks) {
    public EffectSpec {
        if (kind == null) throw new IllegalArgumentException("kind");
        if (amplifier < 0) throw new IllegalArgumentException("amplifier < 0");
        if (durationTicks <= 0) throw new IllegalArgumentException("duration <= 0");
    }

    public static EffectSpec seconds(EffectKind kind, int amplifier, double seconds) {
        return new EffectSpec(kind, amplifier, (int) Math.round(seconds * 20.0));
    }
}
