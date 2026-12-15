package com.manacharms;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/** {@code /manacharms give <players> <effect> [band]}: a modular ring or charm (op level 2). */
public final class CharmCommand {
    private static final List<String> BANDS = List.of("copper", "iron", "gold", "diamond", "netherite");

    private CharmCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("manacharms").requires(s -> s.hasPermission(2))
                .then(Commands.literal("give")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("effect", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(Effect.values()).map(Effect::id), b))
                                        .executes(c -> give(c, "iron"))
                                        .then(Commands.argument("band", StringArgumentType.word())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(BANDS, b))
                                                .executes(c -> give(c, StringArgumentType.getString(c, "band"))))))));
    }

    private static int give(CommandContext<CommandSourceStack> c, String band) throws CommandSyntaxException {
        String id = StringArgumentType.getString(c, "effect");
        Effect effect = Effect.byId(id);
        if (effect == null) {
            c.getSource().sendFailure(Component.translatable("commands.manacharms.give.unknown", id));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer player : players) {
            ItemStack stack;
            try {
                stack = ModularCharms.make(effect, band);
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger(CharmCommand.class).error("Couldn't make {} with a {} band", id, band, e);
                throw e;
            }
            Component name;
            try {
                name = stack.getHoverName();
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger(CharmCommand.class).error("Couldn't name {}", stack.getTag(), e);
                throw e;
            }
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            c.getSource().sendSuccess(() -> Component.translatable("commands.manacharms.give.done", name,
                    player.getDisplayName()), true);
        }
        return players.size();
    }
}
