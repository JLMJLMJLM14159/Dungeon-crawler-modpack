package com.baseshop;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The shop counter: right-click to open the shop (only at the base). */
public final class ShopCounterBlock extends Block {
    public ShopCounterBlock(Properties props) {
        super(props);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            if (Access.canOpen(sp)) ShopActions.open(sp, pos);
            else sp.displayClientMessage(Component.translatable("baseshop.closed"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
