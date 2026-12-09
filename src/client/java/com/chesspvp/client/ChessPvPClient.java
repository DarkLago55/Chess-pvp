package com.chesspvp.client;

import com.chesspvp.ChessPvP;
import com.chesspvp.mc.payload.AbilityKeyPayload;
import com.chesspvp.mc.payload.DashPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class ChessPvPClient implements ClientModInitializer {
    private static KeyMapping ability1;
    private static KeyMapping ability2;
    private static KeyMapping reroll;
    private static KeyMapping info;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(ChessPvP.id("main"));
        ability1 = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.chesspvp.ability1", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, category));
        ability2 = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.chesspvp.ability2", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category));
        reroll = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.chesspvp.reroll", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, category));
        info = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.chesspvp.info", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, category));

        ClientTickEvents.END_CLIENT_TICK.register(ChessPvPClient::onTick);

        ClientPlayNetworking.registerGlobalReceiver(DashPayload.TYPE,
                (payload, context) -> ClientDash.start(payload));

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, ChessPvP.id("hud"), ChessHud::extract);
    }

    private static void onTick(Minecraft client) {
        if (client.player == null) return;
        while (ability1.consumeClick()) send(AbilityKeyPayload.ABILITY_1);
        while (ability2.consumeClick()) send(AbilityKeyPayload.ABILITY_2);
        while (reroll.consumeClick()) send(AbilityKeyPayload.REROLL);
        while (info.consumeClick()) send(AbilityKeyPayload.INFO);
        ClientDash.tick(client);
    }

    private static void send(int action) {
        ClientPlayNetworking.send(new AbilityKeyPayload(action));
    }
}
