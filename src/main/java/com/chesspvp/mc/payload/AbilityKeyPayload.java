package com.chesspvp.mc.payload;

import com.chesspvp.ChessPvP;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: a Chess PvP key was pressed. */
public record AbilityKeyPayload(int action) implements CustomPacketPayload {
    public static final int ABILITY_1 = 0;
    public static final int ABILITY_2 = 1;
    public static final int REROLL = 2;
    public static final int INFO = 3;

    public static final CustomPacketPayload.Type<AbilityKeyPayload> TYPE =
            new CustomPacketPayload.Type<>(ChessPvP.id("ability_key"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityKeyPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, AbilityKeyPayload::action, AbilityKeyPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
