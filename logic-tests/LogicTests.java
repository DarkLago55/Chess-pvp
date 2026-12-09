import com.chesspvp.core.*;

import java.util.*;

/**
 * Plain-Java tests for everything in com.chesspvp.core (no Minecraft needed).
 * Run with ./run-logic-tests.sh
 */
public class LogicTests {
    static int passed = 0;
    static final List<String> failures = new ArrayList<>();

    static void check(boolean ok, String name) {
        if (ok) passed++;
        else failures.add(name);
    }

    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-9; }
    static boolean vec(double[] v, double x, double y, double z) {
        return Math.abs(v[0] - x) < 1e-9 && Math.abs(v[1] - y) < 1e-9 && Math.abs(v[2] - z) < 1e-9;
    }

    public static void main(String[] args) {
        weapons();
        pieces();
        perks();
        reroll();
        promotion();
        cooldowns();
        combat();
        aim();
        rules();
        langKeys();

        System.out.println("passed: " + passed + ", failed: " + failures.size());
        for (String f : failures) System.out.println("  FAIL: " + f);
        if (!failures.isEmpty()) System.exit(1);
    }

    static void weapons() {
        String[][] cases = {
                {"diamond_sword", "SWORD"}, {"netherite_sword", "SWORD"}, {"wooden_sword", "SWORD"}, {"copper_sword", "SWORD"},
                {"iron_axe", "AXE"}, {"stone_axe", "AXE"}, {"diamond_pickaxe", "OTHER"}, {"diamond_shovel", "OTHER"},
                {"iron_spear", "SPEAR"}, {"netherite_spear", "SPEAR"}, {"mace", "MACE"}, {"trident", "TRIDENT"},
                {"bow", "BOW"}, {"crossbow", "CROSSBOW"}, {"shield", "OTHER"}, {"golden_apple", "OTHER"},
                {"ruby_axe", "AXE"}, {"longbow", "OTHER"}, {"hunting_bow", "BOW"}, {"SWORD", "SWORD"},
        };
        for (String[] c : cases) {
            check(WeaponType.classify(false, c[0]).name().equals(c[1]), "classify " + c[0] + " -> " + c[1]
                    + " but was " + WeaponType.classify(false, c[0]));
        }
        check(WeaponType.classify(true, "diamond_sword") == WeaponType.FIST, "empty hand is FIST");
        check(WeaponType.classify(false, null) == WeaponType.OTHER, "null path is OTHER");
        check(WeaponType.BOW.isRanged() && WeaponType.CROSSBOW.isRanged() && WeaponType.TRIDENT.isRanged(), "ranged set");
        check(!WeaponType.SWORD.isRanged() && !WeaponType.FIST.isRanged(), "melee not ranged");
    }

    static void pieces() {
        check(Piece.values().length == 6, "six pieces");
        Set<String> ids = new HashSet<>();
        Set<String> abilityIds = new HashSet<>();
        for (Piece p : Piece.values()) {
            check(ids.add(p.id()), "unique piece id " + p.id());
            check(abilityIds.add(p.ability(0).id()) && abilityIds.add(p.ability(1).id()), "unique ability ids of " + p.id());
            check(p.ability(0).id().startsWith(p.id() + "_") && p.ability(1).id().startsWith(p.id() + "_"), "ability id prefix " + p.id());
            check(p.ability(0).cooldownTicks() >= 20 && p.ability(1).cooldownTicks() >= 20, "cooldown >= 1s " + p.id());
            check(p.points() >= 1, "points " + p.id());
            check(Piece.byId(p.id()).orElse(null) == p, "byId " + p.id());
            check(Piece.byId(p.id().toUpperCase()).orElse(null) == p, "byId case-insensitive " + p.id());
            check((p.argb() >>> 24) == 0xFF, "opaque colour " + p.id());
            check(p.symbol().length() == 1, "symbol is one char " + p.id());
        }
        check(Piece.byId("dragon").isEmpty() && Piece.byId(null).isEmpty() && Piece.byId("").isEmpty(), "byId rejects junk");
        check(Piece.QUEEN.points() == 9 && Piece.PAWN.points() == 1 && Piece.ROOK.points() == 5, "classic piece values");
        boolean threw = false;
        try { Piece.PAWN.ability(2); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "ability slot 2 rejected");
        // piece order must match the default reroll weight order
        check(Piece.values()[0] == Piece.PAWN && Piece.values()[5] == Piece.KING, "piece order pawn..king");
    }

    static void perks() {
        Set<String> perkIds = new HashSet<>();
        Map<WeaponType, Integer> perWeapon = new EnumMap<>(WeaponType.class);
        int total = 0;
        for (Piece p : Piece.values()) {
            Map<WeaponType, Perk> m = PerkTable.forPiece(p);
            check(m.size() >= 4, p.id() + " has at least 4 perks (has " + m.size() + ")");
            for (Map.Entry<WeaponType, Perk> e : m.entrySet()) {
                Perk perk = e.getValue();
                total++;
                check(perk.id().equals(p.id() + "_" + e.getKey().id()), "perk id " + perk.id());
                check(perkIds.add(perk.id()), "unique perk id " + perk.id());
                check(e.getKey() != WeaponType.OTHER, "no perk for OTHER on " + p.id());
                check(PerkTable.get(p, e.getKey()) == perk, "get() finds " + perk.id());
                boolean hasEffect = perk.bonusDamage() > 0 || perk.lifesteal() > 0 || perk.targetEffect() != null
                        || perk.selfEffect() != null || perk.cooldownReduction() > 0 || !perk.passives().isEmpty();
                check(hasEffect, perk.id() + " actually does something");
                check(perk.bonusDamage() <= 4.0, perk.id() + " damage bonus is sane");
                perWeapon.merge(e.getKey(), 1, Integer::sum);
            }
            check(PerkTable.get(p, WeaponType.OTHER) == null, "OTHER gives no perk to " + p.id());
        }
        for (WeaponType w : WeaponType.values()) {
            if (w == WeaponType.OTHER) continue;
            check(perWeapon.getOrDefault(w, 0) >= 3, "weapon " + w + " is used by at least 3 pieces (" + perWeapon.getOrDefault(w, 0) + ")");
        }
        check(PerkTable.all().size() == total, "all() size");
        check(PerkTable.get(null, WeaponType.SWORD) == null && PerkTable.get(Piece.KING, null) == null, "null-safe get");
        // spot checks of the documented examples
        check(PerkTable.get(Piece.KING, WeaponType.SWORD).lifesteal() > 0, "king sword lifesteal");
        check(PerkTable.get(Piece.KNIGHT, WeaponType.SPEAR).bonusDamage() == 3.0, "knight spear damage");
        check(PerkTable.get(Piece.QUEEN, WeaponType.BOW).cooldownReduction() == 0.25, "queen bow cooldown");
        boolean rejected = false;
        try { Perk.builder("x").lifesteal(2).build(); } catch (IllegalArgumentException e) { rejected = true; }
        check(rejected, "lifesteal > 1 rejected");
    }

    static void reroll() {
        Random rnd = new Random(12345);
        int[] weights = {4, 3, 3, 3, 2, 2};
        // never the same piece
        boolean same = false;
        for (Piece cur : Piece.values()) {
            for (int i = 0; i < 5000; i++) {
                if (Reroll.roll(cur, rnd, weights, false) == cur) same = true;
            }
        }
        check(!same, "reroll never returns the current piece when allowSame=false");

        // distribution from "no piece" follows the weights
        int n = 170000;
        int[] counts = new int[6];
        for (int i = 0; i < n; i++) counts[Reroll.roll(null, rnd, weights, true).ordinal()]++;
        int sum = 17;
        for (int i = 0; i < 6; i++) {
            double expected = (double) weights[i] / sum;
            double actual = (double) counts[i] / n;
            check(Math.abs(expected - actual) < 0.01, "weight share of " + Piece.values()[i] + " expected " + expected + " got " + actual);
        }

        // zero weight means never
        int[] noKing = {1, 1, 1, 1, 1, 0};
        boolean king = false;
        for (int i = 0; i < 20000; i++) if (Reroll.roll(null, rnd, noKing, true) == Piece.KING) king = true;
        check(!king, "zero weight is never rolled");

        // all zero / only current piece has weight: still returns something valid and different
        int[] zeros = {0, 0, 0, 0, 0, 0};
        for (int i = 0; i < 2000; i++) {
            Piece r = Reroll.roll(Piece.ROOK, rnd, zeros, false);
            check(r != Piece.ROOK, "all-zero weights fall back to any other piece");
        }
        int[] onlyPawn = {1, 0, 0, 0, 0, 0};
        for (int i = 0; i < 2000; i++) {
            Piece r = Reroll.roll(Piece.PAWN, rnd, onlyPawn, false);
            check(r != Piece.PAWN, "only-current-has-weight falls back to another piece");
        }
        // every piece is reachable
        Set<Piece> seen = EnumSet.noneOf(Piece.class);
        for (int i = 0; i < 5000; i++) seen.add(Reroll.roll(Piece.PAWN, rnd, weights, false));
        check(seen.size() == 5 && !seen.contains(Piece.PAWN), "five other pieces reachable from pawn");
        // null weights array is tolerated
        check(Reroll.roll(null, rnd, null, true) != null, "null weights tolerated");
    }

    static void promotion() {
        check(Promotion.shouldPromote(Piece.PAWN, 4, 4, true), "pawn promotes at threshold");
        check(!Promotion.shouldPromote(Piece.PAWN, 3, 4, true), "pawn not before threshold");
        check(!Promotion.shouldPromote(Piece.PAWN, 9, 4, false), "disabled promotion");
        check(!Promotion.shouldPromote(Piece.KNIGHT, 99, 4, true), "only pawns promote");
        Random rnd = new Random(7);
        int n = 100000;
        int[] c = new int[6];
        for (int i = 0; i < n; i++) c[Promotion.roll(rnd).ordinal()]++;
        check(c[Piece.PAWN.ordinal()] == 0 && c[Piece.KING.ordinal()] == 0, "never promotes to pawn or king");
        check(Math.abs(c[Piece.QUEEN.ordinal()] / (double) n - 0.35) < 0.01, "queen 35%");
        check(Math.abs(c[Piece.ROOK.ordinal()] / (double) n - 0.25) < 0.01, "rook 25%");
        check(Math.abs(c[Piece.BISHOP.ordinal()] / (double) n - 0.20) < 0.01, "bishop 20%");
        check(Math.abs(c[Piece.KNIGHT.ordinal()] / (double) n - 0.20) < 0.01, "knight 20%");
    }

    static void cooldowns() {
        check(Cooldowns.effective(200, 1.0, 0.0) == 200, "plain cooldown");
        check(Cooldowns.effective(200, 0.5, 0.0) == 100, "multiplier 0.5");
        check(Cooldowns.effective(200, 1.0, 0.25) == 150, "perk reduction 25%");
        check(Cooldowns.effective(200, 2.0, 0.5) == 200, "multiplier and perk combine");
        check(Cooldowns.effective(30, 0.1, 0.5) == Cooldowns.MIN_TICKS, "never below one second");
        check(Cooldowns.remaining(100, 40) == 60, "remaining");
        check(Cooldowns.remaining(40, 100) == 0, "remaining never negative");
        check(Cooldowns.remaining(Long.MAX_VALUE, 0) == Integer.MAX_VALUE, "remaining clamps");
        check(Cooldowns.secondsCeil(1) == 1 && Cooldowns.secondsCeil(20) == 1 && Cooldowns.secondsCeil(21) == 2 && Cooldowns.secondsCeil(0) == 0, "secondsCeil");
    }

    static void combat() {
        check(near(Combat.underdogBonus(Piece.PAWN, Piece.QUEEN), 4.0), "underdog vs queen");
        check(near(Combat.underdogBonus(Piece.PAWN, Piece.ROOK), 2.0), "underdog vs rook");
        check(near(Combat.underdogBonus(Piece.PAWN, Piece.KNIGHT), 1.0), "underdog vs knight");
        check(near(Combat.underdogBonus(Piece.PAWN, Piece.BISHOP), 1.0), "underdog vs bishop");
        check(near(Combat.underdogBonus(Piece.PAWN, Piece.KING), 1.5), "underdog vs king");
        check(near(Combat.underdogBonus(Piece.PAWN, Piece.PAWN), 0.0), "no underdog vs pawn");
        check(near(Combat.underdogBonus(Piece.PAWN, null), 0.0), "no underdog vs nobody");
        check(near(Combat.underdogBonus(Piece.QUEEN, Piece.KING), 0.0), "only pawns get underdog");
        check(near(Combat.captureReward(Piece.QUEEN), 9.0), "capture queen");
        check(near(Combat.captureReward(Piece.PAWN), 1.0), "capture pawn");
        check(near(Combat.captureReward(Piece.KING), Combat.CHECKMATE_REWARD), "capture king = checkmate");
        check(Combat.captureReward(null) > 0, "capture of unknown piece still pays");
    }

    static void aim() {
        check(vec(Aim.horizontal(0), 0, 0, 1), "yaw 0 = +Z");
        check(vec(Aim.horizontal(90), -1, 0, 0), "yaw 90 = -X");
        check(vec(Aim.horizontal(180), 0, 0, -1), "yaw 180 = -Z");
        check(vec(Aim.horizontal(-90), 1, 0, 0), "yaw -90 = +X");
        check(vec(Aim.look(0, 90), 0, -1, 0), "pitch 90 = straight down");
        check(vec(Aim.look(0, -90), 0, 1, 0), "pitch -90 = straight up");
        check(vec(Aim.look(0, 0), 0, 0, 1), "look level south");

        check(vec(Aim.snapCardinal(10), 0, 0, 1), "cardinal 10 -> south");
        check(vec(Aim.snapCardinal(50), -1, 0, 0), "cardinal 50 -> west");
        check(vec(Aim.snapCardinal(-100), 1, 0, 0), "cardinal -100 -> east");
        check(vec(Aim.snapCardinal(170), 0, 0, -1), "cardinal 170 -> north");
        check(vec(Aim.snapCardinal(380), 0, 0, 1), "cardinal 380 -> south (wraps)");

        double s = Math.sqrt(0.5);
        check(vec(Aim.snapDiagonal(30), -s, 0, s), "diagonal 30 -> SW-ish (yaw 45)");
        check(vec(Aim.snapDiagonal(100), -s, 0, -s), "diagonal 100 -> yaw 135");
        check(vec(Aim.snapDiagonal(-170), s, 0, -s), "diagonal -170 -> yaw -135");
        check(vec(Aim.snapDiagonal(-10), s, 0, s), "diagonal -10 -> yaw -45");
        for (double yaw = -720; yaw <= 720; yaw += 7.3) {
            double[] d = Aim.snapDiagonal(yaw);
            check(near(Math.abs(d[0]), s) && near(Math.abs(d[2]), s) && near(d[1], 0), "diagonal is a true diagonal at yaw " + yaw);
            double[] c = Aim.snapCardinal(yaw);
            check((near(Math.abs(c[0]), 1) && near(c[2], 0)) || (near(Math.abs(c[2]), 1) && near(c[0], 0)), "cardinal is axis aligned at yaw " + yaw);
        }
        double[] look = Aim.look(0, 0);
        check(Aim.inCone(look, 0, 0, 5, 0.9), "straight ahead is in cone");
        check(!Aim.inCone(look, 0, 0, -5, 0.0), "behind is outside cone");
        check(!Aim.inCone(look, 5, 0, 1, 0.5), "far to the side is outside narrow cone");
        check(Aim.inCone(look, 0, 0, 0, 0.99), "same position counts as in cone");
        check(vec(Aim.awayFrom(0, 0, 3, 0), 1, 0, 0), "away +X");
        check(vec(Aim.awayFrom(1, 1, 1, 1), 0, 0, 1), "away from same spot is defined");
    }

    static void rules() {
        Rules r = new Rules();
        check(r.sanitize().rerollWeights.length == 6, "default weights have 6 entries");
        r.rerollCooldownSeconds = -5; r.promotionKills = 0; r.cooldownMultiplier = Double.NaN; r.damageMultiplier = 99;
        r.rerollWeights = new int[]{-1, -2, -3, 0, 0, 0};
        r.sanitize();
        check(r.rerollCooldownSeconds == 0, "negative cooldown clamped");
        check(r.promotionKills == 1, "promotion kills clamped");
        check(r.cooldownMultiplier >= 0.1 && r.cooldownMultiplier <= 10, "NaN multiplier fixed");
        check(r.damageMultiplier == 10.0, "damage multiplier capped");
        int sum = 0; for (int w : r.rerollWeights) sum += w;
        check(sum > 0, "all-zero weights repaired");
        Rules r2 = new Rules(); r2.rerollWeights = new int[]{1, 2}; r2.sanitize();
        check(r2.rerollWeights.length == 6, "wrong-length weights repaired");
        Rules r3 = new Rules(); r3.rerollWeights = null; r3.sanitize();
        check(r3.rerollWeights != null, "null weights repaired");
    }

    static void langKeys() {
        List<String> keys = LangKeys.dynamicKeys();
        check(new HashSet<>(keys).size() == keys.size(), "dynamic lang keys are unique");
        check(keys.contains("piece.chesspvp.queen") && keys.contains("ability.chesspvp.rook_charge.name")
                && keys.contains("perk.chesspvp.knight_spear") && keys.contains("weapon.chesspvp.fist")
                && keys.contains("item.chesspvp.king_token"), "expected keys present");
        // 6 pieces x 8 + all perks + 9 weapons
        check(keys.size() == 6 * 8 + PerkTable.all().size() + WeaponType.values().length, "dynamic key count");
    }
}
