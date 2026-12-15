package com.baseshop;

import com.baseshop.core.Account;
import com.baseshop.core.Money;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** /balance and /balance give for everyone; /balance <player>, set and add for operators. */
public final class BalanceCommand {
    private BalanceCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        register(e.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("balance")
                .executes(c -> show(c, c.getSource().getPlayerOrException(), true))
                .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", StringArgumentType.word())
                                        .executes(c -> change(c, true)))))
                .then(Commands.literal("add").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", StringArgumentType.word())
                                        .executes(c -> change(c, false)))))
                .then(Commands.literal("give")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", StringArgumentType.word())
                                        .executes(BalanceCommand::give))))
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                        .executes(c -> show(c, EntityArgument.getPlayer(c, "player"), false))));
    }

    private static int show(CommandContext<CommandSourceStack> c, ServerPlayer p, boolean own) {
        long cents = ShopData.get(p.getServer()).account(p.getUUID()).balance();
        Component msg = own ? Component.translatable("baseshop.balance", Money.format(cents))
                : Component.translatable("baseshop.balance_of", p.getDisplayName(), Money.format(cents));
        c.getSource().sendSuccess(() -> msg, false);
        return 1;
    }

    private static int change(CommandContext<CommandSourceStack> c, boolean set) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        long amount;
        try {
            amount = Money.parseDollars(StringArgumentType.getString(c, "amount"));
        } catch (RuntimeException ex) {
            c.getSource().sendFailure(Component.translatable("baseshop.bad_amount"));
            return 0;
        }
        ShopData data = ShopData.get(p.getServer());
        Account<ItemStack> a = data.account(p.getUUID());
        a.add(set ? amount - a.balance() : amount);
        data.setDirty();
        long now = a.balance();
        c.getSource().sendSuccess(() -> Component.translatable("baseshop.balance_of", p.getDisplayName(), Money.format(now)), true);
        return 1;
    }

    private static int give(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer from = c.getSource().getPlayerOrException();
        ServerPlayer to = EntityArgument.getPlayer(c, "player");
        long amount;
        try {
            amount = Money.parseDollars(StringArgumentType.getString(c, "amount"));
        } catch (RuntimeException ex) {
            c.getSource().sendFailure(Component.translatable("baseshop.bad_amount"));
            return 0;
        }
        ShopData data = ShopData.get(from.getServer());
        Account<ItemStack> mine = data.account(from.getUUID());
        Account.Status s = Account.give(mine, data.account(to.getUUID()), amount);
        switch (s) {
            case OK -> {
                data.setDirty();
                c.getSource().sendSuccess(() -> Component.translatable("baseshop.gave",
                        Money.format(amount), to.getDisplayName(), Money.format(mine.balance())), false);
                to.sendSystemMessage(Component.translatable("baseshop.got", from.getDisplayName(), Money.format(amount)));
                return 1;
            }
            case TOO_POOR -> c.getSource().sendFailure(Component.translatable("baseshop.give_too_poor", Money.format(mine.balance())));
            case SAME_ACCOUNT -> c.getSource().sendFailure(Component.translatable("baseshop.give_self"));
            default -> c.getSource().sendFailure(Component.translatable("baseshop.bad_amount"));
        }
        return 0;
    }
}
