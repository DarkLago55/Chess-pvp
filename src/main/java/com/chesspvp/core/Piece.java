package com.chesspvp.core;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The six chess pieces. Each has two abilities (keys R and G by default),
 * a passive bonus and a capture value used for rewards and the pawn's underdog bonus.
 * The order of the constants is also the order of {@link Rules#rerollWeights}.
 */
public enum Piece {
    PAWN("pawn", "♙", 1, 0xFFE8E8E8,
            new Ability("pawn_advance", 160),
            new Ability("pawn_en_passant", 440),
            List.of()),
    KNIGHT("knight", "♘", 3, 0xFF57C7FF,
            new Ability("knight_leap", 120),
            new Ability("knight_fork", 280),
            List.of(Passive.always(EffectKind.JUMP_BOOST, 0))),
    BISHOP("bishop", "♗", 3, 0xFFB77BFF,
            new Ability("bishop_diagonal", 140),
            new Ability("bishop_sanctify", 600),
            List.of(Passive.outOfCombat(EffectKind.REGENERATION, 0))),
    ROOK("rook", "♖", 5, 0xFFFF9F43,
            new Ability("rook_fortress", 500),
            new Ability("rook_charge", 320),
            List.of(Passive.whileSneaking(EffectKind.RESISTANCE, 0))),
    QUEEN("queen", "♕", 9, 0xFFFF5C8A,
            new Ability("queen_charge", 240),
            new Ability("queen_dominion", 700),
            List.of(Passive.always(EffectKind.SPEED, 0), Passive.always(EffectKind.GLOWING, 0))),
    KING("king", "♔", 4, 0xFFFFD84D,
            new Ability("king_decree", 800),
            new Ability("king_step", 200),
            List.of(Passive.always(EffectKind.RESISTANCE, 0)));

    private final String id;
    private final String symbol;
    private final int points;
    private final int argb;
    private final Ability primary;
    private final Ability secondary;
    private final List<Passive> passives;

    Piece(String id, String symbol, int points, int argb, Ability primary, Ability secondary, List<Passive> passives) {
        this.id = id;
        this.symbol = symbol;
        this.points = points;
        this.argb = argb;
        this.primary = primary;
        this.secondary = secondary;
        this.passives = passives;
    }

    public String id() { return id; }
    public String symbol() { return symbol; }
    public int points() { return points; }
    public int argb() { return argb; }
    public List<Passive> passives() { return passives; }

    /** @param slot 0 = first ability, 1 = second ability */
    public Ability ability(int slot) {
        if (slot == 0) return primary;
        if (slot == 1) return secondary;
        throw new IllegalArgumentException("slot " + slot);
    }

    public static Optional<Piece> byId(String id) {
        if (id == null) return Optional.empty();
        String s = id.toLowerCase(Locale.ROOT);
        for (Piece p : values()) {
            if (p.id.equals(s)) return Optional.of(p);
        }
        return Optional.empty();
    }
}
