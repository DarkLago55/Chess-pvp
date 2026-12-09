package com.chesspvp.core;

/** Cooldown arithmetic. Times are game ticks (20 per second). */
public final class Cooldowns {
    public static final int MIN_TICKS = 20;

    private Cooldowns() {}

    /**
     * @param base          the ability's listed cooldown
     * @param multiplier    server setting (Rules.cooldownMultiplier)
     * @param perkReduction held-weapon perk, 0.2 = 20 % shorter
     */
    public static int effective(int base, double multiplier, double perkReduction) {
        double v = base * multiplier * (1.0 - perkReduction);
        return (int) Math.max(MIN_TICKS, Math.round(v));
    }

    public static int remaining(long endTick, long nowTick) {
        long r = endTick - nowTick;
        if (r <= 0) return 0;
        return r > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) r;
    }

    public static int secondsCeil(int ticks) {
        return (ticks + 19) / 20;
    }
}
