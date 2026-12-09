package com.chesspvp.mc.payload;

import com.chesspvp.ChessPvP;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: push the receiving player.
 * A player's movement is decided by their own client, so dashes and knockback are
 * sent as a small instruction instead of changing the server-side velocity.
 * Speeds are in thousandths of a block per tick.
 * For {@code ticks} client ticks the horizontal velocity is set to (mx, mz);
 * on the first tick my is added to the vertical velocity.
 */
public record DashPayload(int mx, int my, int mz, int ticks) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DashPayload> TYPE =
            new CustomPacketPayload.Type<>(ChessPvP.id("dash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DashPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, DashPayload::mx,
            ByteBufCodecs.INT, DashPayload::my,
            ByteBufCodecs.INT, DashPayload::mz,
            ByteBufCodecs.VAR_INT, DashPayload::ticks,
            DashPayload::new);

    public static DashPayload of(double x, double y, double z, int ticks) {
        return new DashPayload(milli(x), milli(y), milli(z), Math.max(1, Math.min(40, ticks)));
    }

    private static int milli(double v) {
        return (int) Math.round(Math.max(-8.0, Math.min(8.0, v)) * 1000.0);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
