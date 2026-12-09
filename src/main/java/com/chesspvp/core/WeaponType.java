package com.chesspvp.core;

import java.util.Locale;

/** The kinds of held items that can trigger a weapon perk. */
public enum WeaponType {
    FIST, SWORD, AXE, SPEAR, MACE, TRIDENT, BOW, CROSSBOW, OTHER;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Weapons that mostly hurt through projectiles. */
    public boolean isRanged() {
        return this == BOW || this == CROSSBOW || this == TRIDENT;
    }

    /**
     * Works out the weapon type from the registry path of the held item
     * (the part after "minecraft:", e.g. "diamond_sword"). Modded tools that
     * follow the usual naming (copper_sword, ruby_axe...) are recognised too.
     *
     * @param emptyHand true if nothing is held
     * @param itemPath  registry path, may be null
     */
    public static WeaponType classify(boolean emptyHand, String itemPath) {
        if (emptyHand) return FIST;
        if (itemPath == null) return OTHER;
        String p = itemPath.toLowerCase(Locale.ROOT);
        if (p.equals("crossbow") || p.endsWith("_crossbow")) return CROSSBOW;
        if (p.equals("bow") || p.endsWith("_bow")) return BOW;
        if (p.equals("trident") || p.endsWith("_trident")) return TRIDENT;
        if (p.equals("mace") || p.endsWith("_mace")) return MACE;
        if (p.equals("sword") || p.endsWith("_sword")) return SWORD;
        if (p.equals("axe") || p.endsWith("_axe")) return AXE;
        if (p.equals("spear") || p.endsWith("_spear")) return SPEAR;
        return OTHER;
    }
}
