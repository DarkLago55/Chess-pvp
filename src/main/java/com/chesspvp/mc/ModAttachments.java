package com.chesspvp.mc;

import com.chesspvp.ChessPvP;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class ModAttachments {
    /** Piece, captures and cooldowns of a player. Saved with the player, copied on death, synced to its owner. */
    public static final AttachmentType<ChessData> CHESS = AttachmentRegistry.create(
            ChessPvP.id("chess"),
            builder -> builder
                    .initializer(() -> ChessData.EMPTY)
                    .persistent(ChessData.CODEC)
                    .copyOnDeath()
                    .syncWith(ChessData.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
    );

    private ModAttachments() {}

    /** Touching this class registers the attachment. */
    public static void init() {
    }
}
