package com.chesspvp.mc;

import com.chesspvp.core.WeaponType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Works out which {@link WeaponType} a held item counts as. Safe on client and server. */
public final class Weapons {
    private Weapons() {}

    public static WeaponType of(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return WeaponType.FIST;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return WeaponType.classify(false, path);
    }
}
