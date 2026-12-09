package com.chesspvp.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.chesspvp.core.EffectKind.*;
import static com.chesspvp.core.WeaponType.*;

/** Every piece x weapon perk in the mod. Weapons without an entry give no perk. */
public final class PerkTable {
    private static final Map<Piece, Map<WeaponType, Perk>> TABLE = new EnumMap<>(Piece.class);

    private PerkTable() {}

    private static void add(Piece piece, WeaponType weapon, Perk.Builder b) {
        TABLE.computeIfAbsent(piece, k -> new EnumMap<>(WeaponType.class)).put(weapon, b.build());
    }

    private static Perk.Builder perk(Piece piece, WeaponType weapon) {
        return Perk.builder(piece.id() + "_" + weapon.id());
    }

    static {
        // ---- KING: tough, royal, protects himself ----
        add(Piece.KING, SWORD, perk(Piece.KING, SWORD).damage(1.5).lifesteal(0.12));
        add(Piece.KING, AXE, perk(Piece.KING, AXE).damage(1.0).onHit(EffectSpec.seconds(WEAKNESS, 0, 4)));
        add(Piece.KING, MACE, perk(Piece.KING, MACE).damage(2.5).passive(Passive.always(RESISTANCE, 1)));
        add(Piece.KING, TRIDENT, perk(Piece.KING, TRIDENT).passive(Passive.always(RESISTANCE, 1)).cooldown(0.10));

        // ---- QUEEN: does everything well ----
        add(Piece.QUEEN, SWORD, perk(Piece.QUEEN, SWORD).damage(2.0).onHit(EffectSpec.seconds(SLOWNESS, 0, 2)));
        add(Piece.QUEEN, SPEAR, perk(Piece.QUEEN, SPEAR).damage(1.0).passive(Passive.always(SPEED, 1)).cooldown(0.15));
        add(Piece.QUEEN, BOW, perk(Piece.QUEEN, BOW).damage(2.0).cooldown(0.25));
        add(Piece.QUEEN, CROSSBOW, perk(Piece.QUEEN, CROSSBOW).damage(3.0).onHit(EffectSpec.seconds(GLOWING, 0, 5)));
        add(Piece.QUEEN, TRIDENT, perk(Piece.QUEEN, TRIDENT).lifesteal(0.08).cooldown(0.20));

        // ---- ROOK: fortress, heavy hitter ----
        add(Piece.ROOK, MACE, perk(Piece.ROOK, MACE).damage(3.0).passive(Passive.always(RESISTANCE, 0)));
        add(Piece.ROOK, AXE, perk(Piece.ROOK, AXE).damage(2.0).onHit(EffectSpec.seconds(SLOWNESS, 0, 2)));
        add(Piece.ROOK, SPEAR, perk(Piece.ROOK, SPEAR).damage(1.0).passive(Passive.always(RESISTANCE, 0)));
        add(Piece.ROOK, FIST, perk(Piece.ROOK, FIST).damage(1.5).lifesteal(0.15));

        // ---- BISHOP: holy support, drains and heals ----
        add(Piece.BISHOP, BOW, perk(Piece.BISHOP, BOW).damage(1.5).lifesteal(0.10));
        add(Piece.BISHOP, TRIDENT, perk(Piece.BISHOP, TRIDENT).passive(Passive.always(REGENERATION, 0)).cooldown(0.20));
        add(Piece.BISHOP, SWORD, perk(Piece.BISHOP, SWORD).damage(0.5).lifesteal(0.15));
        add(Piece.BISHOP, FIST, perk(Piece.BISHOP, FIST).damage(1.0).passive(Passive.always(SPEED, 0))
                .onHit(EffectSpec.seconds(WEAKNESS, 0, 3)));

        // ---- KNIGHT: mobile lancer ----
        add(Piece.KNIGHT, SPEAR, perk(Piece.KNIGHT, SPEAR).damage(3.0).passive(Passive.always(SPEED, 0)).cooldown(0.20));
        add(Piece.KNIGHT, SWORD, perk(Piece.KNIGHT, SWORD).damage(1.5).passive(Passive.always(SPEED, 0)));
        add(Piece.KNIGHT, AXE, perk(Piece.KNIGHT, AXE).damage(2.5).onHit(EffectSpec.seconds(SLOWNESS, 0, 2)));
        add(Piece.KNIGHT, MACE, perk(Piece.KNIGHT, MACE).damage(2.5).onHitSelf(EffectSpec.seconds(SPEED, 0, 3)));
        add(Piece.KNIGHT, CROSSBOW, perk(Piece.KNIGHT, CROSSBOW).damage(1.5).cooldown(0.20));

        // ---- PAWN: scrappy, gets something from every weapon ----
        add(Piece.PAWN, FIST, perk(Piece.PAWN, FIST).damage(1.5).passive(Passive.always(SPEED, 0)));
        add(Piece.PAWN, AXE, perk(Piece.PAWN, AXE).damage(1.5).lifesteal(0.10));
        add(Piece.PAWN, SPEAR, perk(Piece.PAWN, SPEAR).damage(1.5).passive(Passive.always(SPEED, 0)));
        add(Piece.PAWN, CROSSBOW, perk(Piece.PAWN, CROSSBOW).damage(2.0).cooldown(0.15));
        add(Piece.PAWN, SWORD, perk(Piece.PAWN, SWORD).damage(1.0).onHitSelf(EffectSpec.seconds(SPEED, 0, 3)));
        add(Piece.PAWN, BOW, perk(Piece.PAWN, BOW).damage(1.5).cooldown(0.10));
    }

    /** @return the perk, or null if this weapon gives the piece nothing */
    public static Perk get(Piece piece, WeaponType weapon) {
        if (piece == null || weapon == null) return null;
        Map<WeaponType, Perk> m = TABLE.get(piece);
        return m == null ? null : m.get(weapon);
    }

    /** All perks of one piece, in weapon order. */
    public static Map<WeaponType, Perk> forPiece(Piece piece) {
        Map<WeaponType, Perk> m = TABLE.get(piece);
        return m == null ? Collections.emptyMap() : Collections.unmodifiableMap(m);
    }

    public static List<Perk> all() {
        List<Perk> out = new ArrayList<>();
        for (Piece p : Piece.values()) out.addAll(forPiece(p).values());
        return out;
    }
}
