package com.chesspvp.core;

import java.util.ArrayList;
import java.util.List;

/** Names of the language keys derived from the piece/ability/perk tables. */
public final class LangKeys {
    public static final String NS = "chesspvp";

    private LangKeys() {}

    public static String piece(Piece p) { return "piece." + NS + "." + p.id(); }
    public static String pieceDesc(Piece p) { return "piece." + NS + "." + p.id() + ".desc"; }
    public static String piecePassive(Piece p) { return "piece." + NS + "." + p.id() + ".passive"; }
    public static String abilityName(Ability a) { return "ability." + NS + "." + a.id() + ".name"; }
    public static String abilityDesc(Ability a) { return "ability." + NS + "." + a.id() + ".desc"; }
    public static String perk(Perk p) { return "perk." + NS + "." + p.id(); }
    public static String weapon(WeaponType w) { return "weapon." + NS + "." + w.id(); }
    public static String token(Piece p) { return "item." + NS + "." + p.id() + "_token"; }

    /** Every key that is built from the tables (the fixed message keys are checked separately). */
    public static List<String> dynamicKeys() {
        List<String> keys = new ArrayList<>();
        for (Piece p : Piece.values()) {
            keys.add(piece(p));
            keys.add(pieceDesc(p));
            keys.add(piecePassive(p));
            keys.add(token(p));
            keys.add(abilityName(p.ability(0)));
            keys.add(abilityDesc(p.ability(0)));
            keys.add(abilityName(p.ability(1)));
            keys.add(abilityDesc(p.ability(1)));
        }
        for (Perk perk : PerkTable.all()) keys.add(perk(perk));
        for (WeaponType w : WeaponType.values()) keys.add(weapon(w));
        return keys;
    }
}
