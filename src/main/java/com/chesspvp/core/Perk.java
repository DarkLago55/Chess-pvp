package com.chesspvp.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A weapon perk: what a piece gets while holding a certain kind of weapon.
 * Language key of the name: perk.chesspvp.&lt;id&gt;
 *
 * @param passives         effects kept up while the weapon is held
 * @param bonusDamage      extra damage (in half hearts) dealt on every hit
 * @param lifesteal        fraction of dealt damage healed back (0.10 = 10 %)
 * @param targetEffect     effect put on the victim on hit (may be null)
 * @param selfEffect       effect the attacker gets on hit (may be null)
 * @param cooldownReduction fraction by which ability cooldowns shrink (0.20 = 20 % faster)
 */
public record Perk(String id, List<Passive> passives, double bonusDamage, double lifesteal,
                   EffectSpec targetEffect, EffectSpec selfEffect, double cooldownReduction) {

    public Perk {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id");
        passives = List.copyOf(passives);
        if (bonusDamage < 0 || lifesteal < 0 || lifesteal > 1) throw new IllegalArgumentException("bad numbers in " + id);
        if (cooldownReduction < 0 || cooldownReduction > 0.5) throw new IllegalArgumentException("bad cooldown reduction in " + id);
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public static final class Builder {
        private final String id;
        private final List<Passive> passives = new ArrayList<>();
        private double bonusDamage;
        private double lifesteal;
        private EffectSpec targetEffect;
        private EffectSpec selfEffect;
        private double cooldownReduction;

        private Builder(String id) {
            this.id = id;
        }

        public Builder passive(Passive p) { passives.add(p); return this; }
        public Builder damage(double d) { bonusDamage = d; return this; }
        public Builder lifesteal(double f) { lifesteal = f; return this; }
        public Builder onHit(EffectSpec e) { targetEffect = e; return this; }
        public Builder onHitSelf(EffectSpec e) { selfEffect = e; return this; }
        public Builder cooldown(double f) { cooldownReduction = f; return this; }

        public Perk build() {
            return new Perk(id, passives, bonusDamage, lifesteal, targetEffect, selfEffect, cooldownReduction);
        }
    }
}
