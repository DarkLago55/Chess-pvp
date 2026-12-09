package com.chesspvp.core;

/** Damage and reward formulas that do not depend on Minecraft. */
public final class Combat {
    /** Extra absorption hearts (in HP) for dropping the enemy king. */
    public static final double CHECKMATE_REWARD = 10.0;

    private Combat() {}

    /**
     * Pawn "underdog" passive: extra damage against more valuable pieces.
     * Queen +4, rook +2, king +1.5, bishop/knight +1, never more than 4.
     */
    public static double underdogBonus(Piece attacker, Piece victim) {
        if (attacker != Piece.PAWN || victim == null || victim.points() <= attacker.points()) return 0;
        return Math.min(4.0, 0.5 * (victim.points() - attacker.points()));
    }

    /** Absorption (HP) the killer gets for capturing a piece. */
    public static double captureReward(Piece victim) {
        if (victim == null) return 2.0;
        if (victim == Piece.KING) return CHECKMATE_REWARD;
        return victim.points();
    }
}
