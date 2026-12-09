package com.chesspvp.mc;

import com.chesspvp.core.Piece;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Everything the mod remembers about one player. Stored as a synced, persistent
 * player attachment, so the client HUD can read it too.
 *
 * @param pieceId    id of the current piece ("" = none)
 * @param kills      captures made as the current piece (drives pawn promotion)
 * @param cd1End     game tick at which ability 1 is ready again
 * @param cd2End     game tick at which ability 2 is ready again
 * @param rerollEnd  game tick at which the player may change piece again
 */
public record ChessData(String pieceId, int kills, long cd1End, long cd2End, long rerollEnd) {

    public static final ChessData EMPTY = new ChessData("", 0, 0L, 0L, 0L);

    public static final Codec<ChessData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("piece", "").forGetter(ChessData::pieceId),
            Codec.INT.optionalFieldOf("kills", 0).forGetter(ChessData::kills),
            Codec.LONG.optionalFieldOf("cd1", 0L).forGetter(ChessData::cd1End),
            Codec.LONG.optionalFieldOf("cd2", 0L).forGetter(ChessData::cd2End),
            Codec.LONG.optionalFieldOf("reroll", 0L).forGetter(ChessData::rerollEnd)
    ).apply(instance, ChessData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChessData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ChessData::pieceId,
            ByteBufCodecs.VAR_INT, ChessData::kills,
            ByteBufCodecs.VAR_LONG, ChessData::cd1End,
            ByteBufCodecs.VAR_LONG, ChessData::cd2End,
            ByteBufCodecs.VAR_LONG, ChessData::rerollEnd,
            ChessData::new);

    /** @return the current piece or null if the player has none (or the stored id is unknown) */
    public Piece piece() {
        return Piece.byId(pieceId).orElse(null);
    }

    /** Switching piece resets the capture counter but keeps cooldowns (so rerolling cannot refresh abilities). */
    public ChessData withPiece(Piece piece) {
        return new ChessData(piece == null ? "" : piece.id(), 0, cd1End, cd2End, rerollEnd);
    }

    public ChessData withKills(int newKills) {
        return new ChessData(pieceId, newKills, cd1End, cd2End, rerollEnd);
    }

    public ChessData withCooldown(int slot, long endTick) {
        return slot == 0
                ? new ChessData(pieceId, kills, endTick, cd2End, rerollEnd)
                : new ChessData(pieceId, kills, cd1End, endTick, rerollEnd);
    }

    public long cooldownEnd(int slot) {
        return slot == 0 ? cd1End : cd2End;
    }

    public ChessData withRerollEnd(long endTick) {
        return new ChessData(pieceId, kills, cd1End, cd2End, endTick);
    }

    public ChessData withCooldownsCleared() {
        return new ChessData(pieceId, kills, 0L, 0L, 0L);
    }
}
