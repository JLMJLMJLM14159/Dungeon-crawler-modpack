package com.endlessgeneration;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Right-click on a floor deeper than your checkpoint: used up, and your runs start on this floor from now on. */
public class WaystoneItem extends Item {
    public WaystoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        DungeonData data = DungeonData.get(sp.getServer());
        Run run = data.runOf(sp.getUUID());
        if (run == null || level.dimension() != EndlessGeneration.DUNGEON) {
            sp.displayClientMessage(Component.translatable("endlessgeneration.waystone.no_run"), true);
            return InteractionResultHolder.fail(stack);
        }
        // In a party run it counts for everyone in the run, as long as it moves someone's checkpoint deeper.
        int checkpoint = data.checkpoint(sp.getUUID());
        if (run.members.stream().noneMatch(m -> Checkpoints.canSet(run.floor, data.checkpoint(m)))) {
            sp.displayClientMessage(Component.translatable("endlessgeneration.waystone.not_deeper", Checkpoints.startFloor(checkpoint)), true);
            return InteractionResultHolder.fail(stack);
        }
        for (java.util.UUID m : run.members)
            if (Checkpoints.canSet(run.floor, data.checkpoint(m))) data.checkpoints.put(m, run.floor);
        data.setDirty();
        if (!sp.getAbilities().instabuild) stack.shrink(1);
        level.playSound(null, sp.blockPosition(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.0f, 1.0f);
        for (java.util.UUID m : run.members) {
            ServerPlayer mp = sp.getServer().getPlayerList().getPlayer(m);
            if (mp == null) continue;
            mp.sendSystemMessage((mp == sp ? Component.translatable("endlessgeneration.waystone.set", run.floor)
                    : Component.translatable("endlessgeneration.waystone.set_by", sp.getDisplayName(), run.floor))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("endlessgeneration.waystone.tooltip").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
