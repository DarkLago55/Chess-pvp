package com.chesspvp.mc;

import com.chesspvp.ChessPvP;
import com.chesspvp.core.Piece;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

public final class ModItems {
    /** Craftable: right-click to roll a new random piece. */
    public static final Item CHAOS_DIE = register("chaos_die", ChaosDieItem::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

    /** Craftable: right-click to become exactly this piece. */
    public static final Map<Piece, Item> TOKENS = new EnumMap<>(Piece.class);

    static {
        for (Piece piece : Piece.values()) {
            TOKENS.put(piece, register(piece.id() + "_token", props -> new PieceTokenItem(props, piece),
                    new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
        }
    }

    public static final ResourceKey<CreativeModeTab> TAB_KEY =
            ResourceKey.create(BuiltInRegistries.CREATIVE_MODE_TAB.key(), ChessPvP.id("chess"));

    public static final CreativeModeTab TAB = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(CHAOS_DIE))
            .title(Component.translatable("creativeTab.chesspvp"))
            .displayItems((params, output) -> {
                output.accept(CHAOS_DIE);
                for (Piece piece : Piece.values()) {
                    output.accept(TOKENS.get(piece));
                }
            })
            .build();

    private ModItems() {}

    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ChessPvP.id(name));
        Item item = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public static void init() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, TAB);
    }
}
