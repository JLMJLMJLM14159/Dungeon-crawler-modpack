package com.endlessgeneration;

import com.endlessgeneration.api.DungeonRunEvent;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** /party invite|accept|leave|list|kick|disband. Anyone can use them (no cheats needed). */
final class PartyCommands {
    private PartyCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("party")
                .executes(PartyCommands::list)
                .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(PartyCommands::invite)))
                .then(Commands.literal("accept").executes(PartyCommands::accept))
                .then(Commands.literal("leave").executes(PartyCommands::leave))
                .then(Commands.literal("list").executes(PartyCommands::list))
                .then(Commands.literal("kick").then(Commands.argument("player", StringArgumentType.word())
                        .suggests((ctx, b) -> {
                            ServerPlayer p = ctx.getSource().getPlayer();
                            PartyBook.Party party = p == null ? null : DungeonData.get(ctx.getSource().getServer()).parties.partyOf(p.getUUID());
                            if (party == null) return b.buildFuture();
                            return SharedSuggestionProvider.suggest(party.members().stream()
                                    .filter(m -> !m.equals(p.getUUID())).map(m -> nameOf(ctx.getSource().getServer(), m)), b);
                        })
                        .executes(PartyCommands::kick)))
                .then(Commands.literal("disband").executes(PartyCommands::disband)));
    }

    static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) return p.getGameProfile().getName();
        return server.getProfileCache().get(id).map(com.mojang.authlib.GameProfile::getName).orElse(id.toString().substring(0, 8));
    }

    private static Component msg(String key, Object... args) {
        return Component.translatable("endlessgeneration.party." + key, args);
    }

    private static boolean fail(CommandContext<CommandSourceStack> ctx, PartyBook.Result r) {
        if (r == PartyBook.Result.OK) return false;
        ctx.getSource().sendFailure(msg("error." + r.name().toLowerCase(java.util.Locale.ROOT)));
        return true;
    }

    /** Sends a message to every online member of a party. */
    private static void tell(MinecraftServer server, PartyBook.Party party, Component message, UUID except) {
        for (UUID m : party.members()) {
            ServerPlayer p = server.getPlayerList().getPlayer(m);
            if (p != null && !m.equals(except)) p.sendSystemMessage(message);
        }
    }

    private static int invite(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer from = ctx.getSource().getPlayerOrException();
        ServerPlayer to = EntityArgument.getPlayer(ctx, "player");
        DungeonData data = DungeonData.get(ctx.getSource().getServer());
        if (fail(ctx, data.parties.invite(from.getUUID(), to.getUUID()))) return 0;
        data.setDirty();
        MutableComponent button = Component.translatable("endlessgeneration.party.accept_button").withStyle(s -> s
                .withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/party accept"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/party accept"))));
        to.sendSystemMessage(msg("invited", from.getDisplayName()).copy().withStyle(ChatFormatting.AQUA).append(" ").append(button));
        ctx.getSource().sendSuccess(() -> msg("invite_sent", to.getDisplayName()), false);
        return 1;
    }

    private static int accept(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        DungeonData data = DungeonData.get(ctx.getSource().getServer());
        if (fail(ctx, data.parties.accept(p.getUUID()))) return 0;
        data.setDirty();
        PartyBook.Party party = data.parties.partyOf(p.getUUID());
        tell(ctx.getSource().getServer(), party, msg("joined", p.getDisplayName()).copy().withStyle(ChatFormatting.AQUA), null);
        return 1;
    }

    /** Someone who stops being in a party also stops being in the party's run, if they're sharing one. */
    private static void leaveSharedRun(DungeonData data, UUID member, DungeonRunEvent.Left.Reason reason) {
        Run run = data.runs.get(member);
        if (run != null && run.members.size() > 1) DungeonEvents.leaveRun(data, run, member, reason, true);
    }

    private static int leave(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        DungeonData data = DungeonData.get(ctx.getSource().getServer());
        PartyBook.Party party = data.parties.partyOf(p.getUUID());
        if (fail(ctx, data.parties.leave(p.getUUID()))) return 0;
        data.setDirty();
        tell(ctx.getSource().getServer(), party, msg("left", p.getDisplayName()).copy().withStyle(ChatFormatting.AQUA), p.getUUID());
        leaveSharedRun(data, p.getUUID(), DungeonRunEvent.Left.Reason.LEFT_PARTY);
        ctx.getSource().sendSuccess(() -> msg("you_left"), false);
        return 1;
    }

    private static int kick(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        MinecraftServer server = ctx.getSource().getServer();
        DungeonData data = DungeonData.get(server);
        PartyBook.Party party = data.parties.partyOf(p.getUUID());
        String name = StringArgumentType.getString(ctx, "player");
        UUID target = party == null ? null : party.members().stream()
                .filter(m -> nameOf(server, m).equalsIgnoreCase(name)).findFirst().orElse(null);
        if (party != null && target == null) target = UUID.nameUUIDFromBytes(name.getBytes());   // nobody: NOT_MEMBER below
        if (fail(ctx, party == null ? PartyBook.Result.NOT_IN_PARTY : data.parties.kick(p.getUUID(), target, server.getPlayerList().getPlayer(target) == null))) return 0;
        data.setDirty();
        ServerPlayer kicked = server.getPlayerList().getPlayer(target);
        if (kicked != null) kicked.sendSystemMessage(msg("kicked_you", p.getDisplayName()).copy().withStyle(ChatFormatting.RED));
        tell(server, party, msg("kicked", nameOf(server, target)).copy().withStyle(ChatFormatting.AQUA), target);
        leaveSharedRun(data, target, DungeonRunEvent.Left.Reason.KICKED);
        return 1;
    }

    private static int disband(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        DungeonData data = DungeonData.get(ctx.getSource().getServer());
        PartyBook.Party party = data.parties.partyOf(p.getUUID());
        if (fail(ctx, data.parties.disband(p.getUUID()))) return 0;
        data.setDirty();
        // A run that's going on carries on: only the party is gone.
        tell(ctx.getSource().getServer(), party, msg("disbanded", p.getDisplayName()).copy().withStyle(ChatFormatting.AQUA), null);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        MinecraftServer server = ctx.getSource().getServer();
        DungeonData data = DungeonData.get(server);
        PartyBook.Party party = data.parties.partyOf(p.getUUID());
        UUID invite = data.parties.inviteFor(p.getUUID());
        if (party == null) {
            p.sendSystemMessage(msg("none"));
            if (invite != null) p.sendSystemMessage(msg("pending", nameOf(server, invite)).copy().withStyle(ChatFormatting.AQUA));
            return 0;
        }
        p.sendSystemMessage(msg("list_header", party.members().size()).copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        for (UUID m : party.members()) {
            MutableComponent line = Component.literal(" - " + nameOf(server, m));
            if (m.equals(party.leader())) line.append(" ").append(msg("tag.leader").copy().withStyle(ChatFormatting.GOLD));
            ServerPlayer mp = server.getPlayerList().getPlayer(m);
            line.append(" ").append(msg(mp == null ? "tag.offline" : "tag.online").copy()
                    .withStyle(mp == null ? ChatFormatting.DARK_GRAY : ChatFormatting.GREEN));
            Run run = data.runs.get(m);
            if (run != null) line.append(" ").append((run.spectating.containsKey(m) ? msg("tag.spectating", run.floor)
                    : msg("tag.in_run", run.floor)).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
            p.sendSystemMessage(line);
        }
        return party.members().size();
    }
}
