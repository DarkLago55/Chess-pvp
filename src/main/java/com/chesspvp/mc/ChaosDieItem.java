package com.chesspvp.mc;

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

/** The Chaos Die: right-click to roll a new random piece. One die is used up per roll. */
public class ChaosDieItem extends Item {
    public ChaosDieItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (user instanceof ServerPlayer player) {
            ItemStack stack = user.getItemInHand(hand);
            return ChessManager.rerollWithDie(player, stack) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.chesspvp.chaos_die").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.chesspvp.chaos_die.key").withStyle(ChatFormatting.DARK_GRAY));
    }
}
