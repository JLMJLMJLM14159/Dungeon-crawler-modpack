package com.dungeonskills;

import com.dungeonskills.core.Payment;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.puffish.skillsmod.api.SkillsAPI;

/** /respec: at the base, for emeralds, refunds every permanent point so the class can be picked again. */
public final class Respec {
    private Respec() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("respec").executes(Respec::run));
    }

    private static int run(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        if (Eg.inRun(p) || Eg.inDungeon(p)) {
            ctx.getSource().sendFailure(Component.translatable("dungeonskills.respec.in_dungeon"));
            return 0;
        }
        int cost = Config.RESPEC_COST.get();
        Inventory inv = p.getInventory();
        long[] pay = Payment.split(inv.countItem(Items.EMERALD), Pockets.count(p, Items.EMERALD), cost);
        if (pay == null) {
            ctx.getSource().sendFailure(Component.translatable("dungeonskills.respec.cost", cost));
            return 0;
        }
        long left = pay[0];
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(Items.EMERALD)) {
                int take = (int) Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        Pockets.take(p, Items.EMERALD, pay[1]);
        SkillsAPI.getCategory(Trees.PERMANENT).ifPresent(c -> c.resetSkills(p));
        Trees.sync(p, Eg.inAnyRun(p));
        ctx.getSource().sendSuccess(() -> Component.translatable("dungeonskills.respec.done"), false);
        return 1;
    }
}
