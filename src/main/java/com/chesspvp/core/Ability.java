package com.chesspvp.core;

/**
 * One activatable ability of a piece.
 * Language keys: ability.chesspvp.&lt;id&gt;.name and ability.chesspvp.&lt;id&gt;.desc
 */
public record Ability(String id, int cooldownTicks) {
    public Ability {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id");
        if (cooldownTicks < 20) throw new IllegalArgumentException("cooldown must be at least 1 second");
    }
}
