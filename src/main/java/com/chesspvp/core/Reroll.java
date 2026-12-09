package com.chesspvp.core;

import java.util.Random;

/** Random piece selection for the Chaos Die and first-join assignment. */
public final class Reroll {
    private Reroll() {}

    /**
     * Picks a random piece using the weights (order = {@link Piece#values()}).
     *
     * @param current   the piece the player has now, may be null
     * @param allowSame if false the current piece can never be rolled again
     */
    public static Piece roll(Piece current, Random rnd, int[] weights, boolean allowSame) {
        Piece[] all = Piece.values();
        int[] w = new int[all.length];
        int total = 0;
        for (int i = 0; i < all.length; i++) {
            w[i] = (weights != null && i < weights.length) ? Math.max(0, weights[i]) : 1;
            if (!allowSame && all[i] == current) w[i] = 0;
            total += w[i];
        }
        if (total <= 0) {
            // every weight was zero (or only the current piece had weight): fall back to "any other piece"
            for (int i = 0; i < all.length; i++) {
                w[i] = (!allowSame && all[i] == current) ? 0 : 1;
                total += w[i];
            }
        }
        int r = rnd.nextInt(total);
        for (int i = 0; i < all.length; i++) {
            r -= w[i];
            if (r < 0) return all[i];
        }
        return all[all.length - 1]; // unreachable
    }
}
