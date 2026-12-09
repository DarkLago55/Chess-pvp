package com.chesspvp.core;

/**
 * Server settings (config/chesspvp.json). Public fields so Gson can read and write them.
 * Everything has a safe default; {@link #sanitize()} clamps hand-edited nonsense.
 */
public final class Rules {
    /** Give every player a random piece the first time they join. */
    public boolean assignOnFirstJoin = true;
    /** Roll a new random piece every time a player respawns after dying. */
    public boolean rerollOnDeath = false;
    /** Seconds before a player may change piece again (Chaos Die, piece tokens). */
    public int rerollCooldownSeconds = 20;
    /** Weights for random pieces in the order pawn, knight, bishop, rook, queen, king. */
    public int[] rerollWeights = {4, 3, 3, 3, 2, 2};
    /** Multiplies every ability cooldown (0.5 = twice as fast, 2 = twice as slow). */
    public double cooldownMultiplier = 1.0;
    /** Multiplies the damage of abilities and weapon-perk bonus damage. */
    public double damageMultiplier = 1.0;
    /** Pawns that get this many captures are promoted. */
    public boolean enablePromotion = true;
    public int promotionKills = 4;
    /** Killing a player grants absorption hearts based on the victim's piece value. */
    public boolean captureRewards = true;
    /** The queen glows (everyone can see her through walls). */
    public boolean queenGlows = true;
    /** Show the HUD hint and chat messages for abilities (server side messages only). */
    public boolean chatFeedback = true;

    public Rules sanitize() {
        rerollCooldownSeconds = clamp(rerollCooldownSeconds, 0, 3600);
        promotionKills = clamp(promotionKills, 1, 100);
        cooldownMultiplier = clamp(cooldownMultiplier, 0.1, 10.0);
        damageMultiplier = clamp(damageMultiplier, 0.0, 10.0);
        if (rerollWeights == null || rerollWeights.length != Piece.values().length) {
            rerollWeights = new int[]{4, 3, 3, 3, 2, 2};
        }
        int sum = 0;
        for (int i = 0; i < rerollWeights.length; i++) {
            rerollWeights[i] = Math.max(0, rerollWeights[i]);
            sum += rerollWeights[i];
        }
        if (sum == 0) rerollWeights = new int[]{1, 1, 1, 1, 1, 1};
        return this;
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    private static double clamp(double v, double lo, double hi) {
        if (Double.isNaN(v)) return lo;
        return Math.max(lo, Math.min(hi, v));
    }
}
