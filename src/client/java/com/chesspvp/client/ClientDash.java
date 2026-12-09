package com.chesspvp.client;

import com.chesspvp.mc.payload.DashPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Applies the server's dash instructions to the local player. Movement is decided by the
 * client in Minecraft, so this is the reliable way to push a player from the server.
 */
public final class ClientDash {
    private static int ticksLeft;
    private static boolean first;
    private static double x;
    private static double y;
    private static double z;

    private ClientDash() {}

    public static void start(DashPayload payload) {
        x = payload.mx() / 1000.0;
        y = payload.my() / 1000.0;
        z = payload.mz() / 1000.0;
        ticksLeft = payload.ticks();
        first = true;
    }

    public static void tick(Minecraft client) {
        if (ticksLeft <= 0) return;
        var player = client.player;
        if (player == null || !player.isAlive()) {
            ticksLeft = 0;
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        double newY = first ? motion.y + y : motion.y;
        player.setDeltaMovement(new Vec3(x, newY, z));
        first = false;
        ticksLeft--;
    }
}
