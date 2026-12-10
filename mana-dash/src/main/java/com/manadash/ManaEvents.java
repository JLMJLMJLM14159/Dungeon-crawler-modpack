package com.manadash;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ManaEvents {
    /** What each player's client was last told, so the bar is only re-sent when it changes. */
    private static final Map<UUID, float[]> SENT = new HashMap<>();

    private ManaEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        setBase(player.getAttribute(ManaDash.MAX_MANA.get()), Config.MAX_MANA.get());
        setBase(player.getAttribute(ManaDash.MANA_REGEN.get()), Config.MANA_REGEN.get());
        Mana.tick(player);
        float mana = (float) Mana.get(player), max = (float) Mana.max(player);
        float[] last = SENT.get(player.getUUID());
        if (last == null || Math.abs(last[0] - mana) >= 0.5f || last[1] != max || (mana >= max && last[0] != mana)) {
            SENT.put(player.getUUID(), new float[]{mana, max});
            Network.sendMana(player, mana, max);
        }
    }

    private static void setBase(AttributeInstance attr, double value) {
        if (attr != null && attr.getBaseValue() != value) attr.setBaseValue(value);
    }

    @SubscribeEvent
    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void respawned(PlayerEvent.PlayerRespawnEvent event) {
        SENT.remove(event.getEntity().getUUID()); // new player entity: full mana, re-send the bar
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ /mana

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("mana").requires(s -> s.hasPermission(2))
                .then(Commands.literal("get").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "player");
                    double mana = Mana.get(p);
                    c.getSource().sendSuccess(() -> Component.translatable("manadash.command.get",
                            p.getDisplayName(), fmt(mana), fmt(Mana.max(p))), false);
                    return (int) mana;
                })))
                .then(Commands.literal("set").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0)).executes(c -> {
                            double amount = DoubleArgumentType.getDouble(c, "amount");
                            Collection<ServerPlayer> ps = EntityArgument.getPlayers(c, "players");
                            ps.forEach(p -> Mana.set(p, amount));
                            c.getSource().sendSuccess(() -> Component.translatable("manadash.command.set", ps.size(), fmt(amount)), true);
                            return ps.size();
                        }))))
                .then(Commands.literal("add").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg()).executes(c -> {
                            double amount = DoubleArgumentType.getDouble(c, "amount");
                            Collection<ServerPlayer> ps = EntityArgument.getPlayers(c, "players");
                            ps.forEach(p -> Mana.add(p, amount));
                            c.getSource().sendSuccess(() -> Component.translatable("manadash.command.add", fmt(amount), ps.size()), true);
                            return ps.size();
                        }))))
                // Takes the mana only from players who have enough; the result is how many did. For spells made with
                // commands: execute if command... isn't available in 1.20.1, so use "execute store success" instead.
                .then(Commands.literal("use").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0)).executes(c -> {
                            double amount = DoubleArgumentType.getDouble(c, "amount");
                            int n = 0;
                            for (ServerPlayer p : EntityArgument.getPlayers(c, "players")) if (Mana.tryUse(p, amount)) n++;
                            if (n == 0) {
                                c.getSource().sendFailure(Component.translatable("manadash.command.use.fail"));
                                return 0;
                            }
                            return n;
                        })))));
    }

    private static String fmt(double d) {
        return String.format(java.util.Locale.ROOT, d == Math.floor(d) ? "%.0f" : "%.1f", d);
    }
}
