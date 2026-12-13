package com.deeppockets;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Right-click in a run: everyone in the run gets their Temporary moved into Safe, then the strongbox is gone. */
public final class Strongbox extends Block {
    public Strongbox(Properties props) { super(props); }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.PASS;
        if (!Runs.inRun(p)) {
            p.displayClientMessage(Component.translatable("deeppockets.strongbox.no_run"), true);
            return InteractionResult.CONSUME;
        }
        EgBridge.strongbox(p);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        return InteractionResult.CONSUME;
    }
}
