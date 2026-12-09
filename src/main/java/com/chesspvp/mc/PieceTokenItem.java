package com.chesspvp.mc;

import com.chesspvp.core.LangKeys;
import com.chesspvp.core.Piece;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A piece token: right-click to become exactly this piece (costly to craft, but not random). */
public class PieceTokenItem extends Item {
    private final Piece piece;

    public PieceTokenItem(Properties properties, Piece piece) {
        super(properties);
        this.piece = piece;
    }

    public Piece piece() {
        return piece;
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (user instanceof ServerPlayer player) {
            ItemStack stack = user.getItemInHand(hand);
            return ChessManager.useToken(player, stack, piece) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.chesspvp.token", Component.translatable(LangKeys.piece(piece)))
                .withStyle(Texts.color(piece)));
        builder.accept(Component.translatable(LangKeys.pieceDesc(piece)).withStyle(ChatFormatting.GRAY));
    }
}
