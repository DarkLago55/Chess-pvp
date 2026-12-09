package com.chesspvp.mc;

import com.chesspvp.mc.payload.AbilityKeyPayload;
import com.chesspvp.mc.payload.DashPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class Net {
    private Net() {}

    /** Runs on both sides: the payload types must be known to client and server. */
    public static void registerPayloads() {
        PayloadTypeRegistry.serverboundPlay().register(AbilityKeyPayload.TYPE, AbilityKeyPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DashPayload.TYPE, DashPayload.CODEC);
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(AbilityKeyPayload.TYPE,
                (payload, context) -> ChessManager.onKey(context.player(), payload.action()));
    }

    /** Pushes a player (see {@link DashPayload}). */
    public static void dash(ServerPlayer target, double x, double y, double z, int ticks) {
        ServerPlayNetworking.send(target, DashPayload.of(x, y, z, ticks));
    }
}
