package com.chesspvp.core;

import java.util.Random;

/** Pawn promotion: enough captures turn a pawn into something better. */
public final class Promotion {
    private Promotion() {}

    public static boolean shouldPromote(Piece piece, int kills, int needed, boolean enabled) {
        return enabled && piece == Piece.PAWN && kills >= needed;
    }

    /** Queen 35 %, rook 25 %, bishop 20 %, knight 20 %. A pawn never promotes to a king. */
    public static Piece roll(Random rnd) {
        int r = rnd.nextInt(100);
        if (r < 35) return Piece.QUEEN;
        if (r < 60) return Piece.ROOK;
        if (r < 80) return Piece.BISHOP;
        return Piece.KNIGHT;
    }
}
