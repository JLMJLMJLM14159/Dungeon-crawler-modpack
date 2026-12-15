package com.endlessgeneration;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.world.level.GameType;
import com.endlessgeneration.api.DungeonRunEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DungeonEvents {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** What a player had when they died in a run (keepInventoryOnDeath). */
    private record DeathSnapshot(ListTag inventory, int xpLevel, float xpProgress, int xpTotal) {}
    private static final Map<UUID, DeathSnapshot> DEATHS = new HashMap<>();

    private DungeonEvents() {}

    /** Whether this player's death is one where their inventory is kept (keepInventoryOnDeath, in a run). */
    static boolean keepingInventory(UUID player) { return DEATHS.containsKey(player); }

    // ------------------------------------------------------------------ commands

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        // Needs cheats (permission level 2): players are meant to start runs from a start pad,
        // a command block running it for them (see README). Command blocks have that level.
        d.register(Commands.literal("start-dungeon")
                .requires(source -> source.hasPermission(2))
                .executes(DungeonEvents::start));
        d.register(Commands.literal("give-up").executes(DungeonEvents::giveUp));
        PartyCommands.register(d);
    }

    private static int start(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        MinecraftServer server = ctx.getSource().getServer();
        DungeonData data = DungeonData.get(server);
        if (data.runs.containsKey(player.getUUID())) {
            ctx.getSource().sendFailure(Component.translatable("endlessgeneration.start.already"));
            return 0;
        }
        // A party starts together, like the other pads: this player is ready, startPadTick does the rest.
        if (data.parties.partyOf(player.getUUID()) != null) {
            START_READY.put(player.getUUID(), server.getTickCount());
            return 1;
        }
        Component failed = startRun(player);
        if (failed != null) {
            ctx.getSource().sendFailure(failed);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("endlessgeneration.start.ok"), false);
        return 1;
    }

    /** Players (in a party) standing on the start pad, with the server tick they were last seen there. */
    private static final Map<UUID, Integer> START_READY = new HashMap<>();
    /** How long (ticks) half or more of each party has been on the start pad. */
    private static final Map<PartyBook.Party, Integer> START_WAIT = new java.util.IdentityHashMap<>();

    /**
     * The start pad for parties: the run starts at once when every member who isn't in a run (online or not) is on
     * it, or after padWaitSeconds with half or more on it. Members who are online come along either way, and anyone on
     * the death screen is respawned to come too (someone who died on the pad still counts as on it).
     */
    private static void startPadTick(MinecraftServer server, DungeonData data) {
        int now = server.getTickCount();
        // A start pad's command block runs every tick. Someone who died on the pad stays on it until it goes.
        START_READY.entrySet().removeIf(e -> now - e.getValue() > 10 && !isDead(server, e.getKey()));
        java.util.Set<PartyBook.Party> parties = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (UUID m : START_READY.keySet()) {
            PartyBook.Party party = data.parties.partyOf(m);
            if (party != null) parties.add(party);
        }
        START_WAIT.keySet().retainAll(parties);
        int need = Config.PAD_WAIT_SECONDS.get() * 20;
        for (PartyBook.Party party : parties) {
            List<UUID> eligible = party.members().stream().filter(m -> !data.runs.containsKey(m)).toList();
            int standing = (int) eligible.stream().filter(START_READY::containsKey).count();
            int waited = START_WAIT.getOrDefault(party, 0);
            RoomRules.Pad state = RoomRules.pad(standing, eligible.size(), waited, need);
            if (state == RoomRules.Pad.GO) {
                START_WAIT.remove(party);
                // Everyone on the death screen respawns and comes along.
                for (UUID m : eligible) if (isDead(server, m)) respawn(server.getPlayerList().getPlayer(m));
                ServerPlayer starter = START_READY.containsKey(party.leader()) ? server.getPlayerList().getPlayer(party.leader()) : null;
                if (starter == null)
                    starter = eligible.stream().filter(START_READY::containsKey).map(m -> server.getPlayerList().getPlayer(m))
                            .filter(java.util.Objects::nonNull).findFirst().orElse(null);
                for (UUID m : party.members()) START_READY.remove(m);
                if (starter == null) continue;
                Component failed = startRun(starter);
                if (failed == null) starter.sendSystemMessage(Component.translatable("endlessgeneration.start.ok"));
                continue;
            }
            Component msg;
            if (state == RoomRules.Pad.COUNTING) {
                START_WAIT.put(party, waited + 5);
                msg = Component.translatable("endlessgeneration.pad.start.counting", standing, eligible.size(), (need - waited + 19) / 20);
            } else {
                START_WAIT.remove(party);
                msg = Component.translatable("endlessgeneration.pad.start.need", standing, eligible.size(), Config.PAD_WAIT_SECONDS.get());
            }
            for (UUID m : eligible) {
                ServerPlayer p = server.getPlayerList().getPlayer(m);
                if (p != null) p.displayClientMessage(msg, true);
            }
        }
    }

    private static boolean isDead(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        return p != null && p.isDeadOrDying();
    }

    /** Respawns a player who's on the death screen, as if they'd clicked Respawn. */
    private static void respawn(ServerPlayer player) {
        player.connection.player = player.getServer().getPlayerList().respawn(player, false);
    }

    /**
     * Starts a run for {@code player} and brings in the members of their party who are online and not in a run.
     * Returns why it couldn't start, or null if it did.
     */
    private static Component startRun(ServerPlayer player) {
        long t0 = System.nanoTime();
        MinecraftServer server = player.getServer();
        DungeonData data = DungeonData.get(server);
        PartyBook.Party party = data.parties.partyOf(player.getUUID());
        // The party members who come along: online and not in a run of their own.
        List<ServerPlayer> others = new java.util.ArrayList<>();
        if (party != null) for (UUID m : party.members()) {
            if (m.equals(player.getUUID())) continue;
            ServerPlayer mp = server.getPlayerList().getPlayer(m);
            if (mp == null) continue;
            if (data.runs.containsKey(m) || mp.isDeadOrDying()) {
                player.sendSystemMessage(Component.translatable("endlessgeneration.start.member_busy", mp.getDisplayName()));
                continue;
            }
            others.add(mp);
        }
        List<ServerPlayer> everyone = new java.util.ArrayList<>();
        everyone.add(player);
        everyone.addAll(others);
        DungeonRunEvent.Starting starting = new DungeonRunEvent.Starting(player,
                Checkpoints.startFloor(data.checkpoint()), everyone);
        if (MinecraftForge.EVENT_BUS.post(starting)) {
            Component why = starting.getMessage() != null ? starting.getMessage()
                    : Component.translatable("endlessgeneration.start.refused");
            // Also on the action bar: from a start pad's command block, the failure goes to the block, not the player.
            player.displayClientMessage(why, true);
            return why;
        }
        ServerLevel dungeon = server.getLevel(EndlessGeneration.DUNGEON);
        List<RoomLibrary.RoomTemplate> library = RoomLibrary.load(server);
        if (dungeon == null || library.isEmpty()) {
            return Component.translatable("endlessgeneration.start.no_rooms");
        }
        // Every run of this player reuses the same two areas. Use one that has nothing left to clear if possible;
        // otherwise what's left of an old run there is cleared first.
        long tLib = System.nanoTime();
        int slot = data.slotFor(player.getUUID());
        int area = pendingIn(data, slot, 0) <= pendingIn(data, slot, 1) ? 0 : 1;
        int pending = clearArea(dungeon, data, slot, area);
        long tClear = System.nanoTime();

        Run run = new Run(player.getUUID(), slot, dungeon.getRandom().nextLong());
        run.beginFloor(Checkpoints.startFloor(data.checkpoint()), area, run.seed);
        BlockPos spawn;
        try {
            spawn = Planner.startRun(dungeon, run, library);
        } catch (Exception e) {
            EndlessGeneration.LOGGER.error("Could not start a run", e);
            return Component.translatable("endlessgeneration.start.no_start");
        }
        run.spawn = spawn;
        for (ServerPlayer p : everyone) {
            run.members.add(p.getUUID());
            run.seenFloor.put(p.getUUID(), run.floor);
            data.runs.put(p.getUUID(), run);
            data.returnPoints.put(p.getUUID(), new DungeonData.ReturnPoint(
                    p.level().dimension(), p.position(), p.getYRot(), p.getXRot()));
        }
        data.setDirty();

        // Build the rooms behind the start room's doors before the player arrives. The rooms past
        // those are built by the tick handler right after, which keeps the start quick.
        Run.PlacedRoom startRoom = run.rooms.get(0);
        Planner.expand(dungeon, run, startRoom, library);
        long tBuild = System.nanoTime();
        startRoom.visited = true;
        for (ServerPlayer p : everyone) {
            p.teleportTo(dungeon, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot(), 0);
            Refill.apply(p);
            if (p != player) p.sendSystemMessage(Component.translatable("endlessgeneration.start.party", player.getDisplayName()));
            showFloor(p, run);
            MinecraftForge.EVENT_BUS.post(new DungeonRunEvent.Entered(p, run.floor));
        }
        long tEnd = System.nanoTime();
        EndlessGeneration.LOGGER.info("Started a run for {} in {} ms (rooms list {} ms, clearing {} old rooms {} ms, building {} rooms {} ms, teleport {} ms)",
                player.getGameProfile().getName(), (tEnd - t0) / 1_000_000, (tLib - t0) / 1_000_000, pending,
                (tClear - tLib) / 1_000_000, run.rooms.size(), (tBuild - tClear) / 1_000_000, (tEnd - tBuild) / 1_000_000);
        return null;
    }

    private static int giveUp(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        DungeonData data = DungeonData.get(ctx.getSource().getServer());
        Run run = data.runs.get(player.getUUID());
        if (run == null) {
            ctx.getSource().sendFailure(Component.translatable("endlessgeneration.giveup.none"));
            return 0;
        }
        int deepest = run.deepest, floor = run.floor;
        leaveRun(data, run, player.getUUID(), DungeonRunEvent.Left.Reason.GAVE_UP, true);
        ctx.getSource().sendSuccess(() -> Component.translatable("endlessgeneration.giveup.ok", floor, deepest), false);
        return 1;
    }

    // ------------------------------------------------------------------ run lifecycle

    /**
     * Ends a run: its rooms are queued to be cleared back to air. Members still in it (spectators: dead party members)
     * are sent home, with their game mode back.
     */
    private static void endRun(MinecraftServer server, DungeonData data, Run run) {
        List<UUID> left = List.copyOf(run.members);
        run.members.clear();
        for (UUID m : left) {
            data.runs.remove(m);
            String mode = run.spectating.remove(m);
            ServerPlayer p = server.getPlayerList().getPlayer(m);
            if (p == null) {
                if (mode != null) data.restoreModes.put(m, mode);
                data.endedWhileAway.add(m);
                continue;
            }
            if (mode != null) p.setGameMode(GameType.byName(mode, GameType.SURVIVAL));
            if (mode != null || p.level().dimension() == EndlessGeneration.DUNGEON) {
                p.sendSystemMessage(Component.translatable("endlessgeneration.end.party_over", run.floor));
                if (!p.isDeadOrDying()) sendHome(p, data);   // on the death screen: respawning sends them home
            }
            MinecraftForge.EVENT_BUS.post(new DungeonRunEvent.Left(p, run.floor, DungeonRunEvent.Left.Reason.RUN_OVER));
        }
        for (Run.PlacedRoom room : run.rooms) data.pendingClear.add(room.box);
        data.setDirty();
        EndlessGeneration.LOGGER.info("Run of {} ended on floor {} at depth {}", run.player, run.floor, run.deepest);
    }

    /**
     * Takes one member out of their run; the run ends once nobody in it is still playing. {@code reason} null means
     * they died (respawning sends them home; no Left event, Died was posted). {@code home}: send them home now.
     */
    static void leaveRun(DungeonData data, Run run, UUID member, DungeonRunEvent.Left.Reason reason, boolean home) {
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        String mode = run.spectating.remove(member);
        run.members.remove(member);
        run.seenFloor.remove(member);
        data.runs.remove(member);
        data.setDirty();
        ServerPlayer p = server.getPlayerList().getPlayer(member);
        if (p != null) {
            if (mode != null) p.setGameMode(GameType.byName(mode, GameType.SURVIVAL));
            if (home && p.level().dimension() == EndlessGeneration.DUNGEON) sendHome(p, data);
            if (reason != null) MinecraftForge.EVENT_BUS.post(new DungeonRunEvent.Left(p, run.floor, reason));
        } else if (mode != null) {
            data.restoreModes.put(member, mode);
        }
        for (UUID m : run.members) {
            ServerPlayer o = server.getPlayerList().getPlayer(m);
            if (o != null && p != null && reason != null)
                o.sendSystemMessage(Component.translatable("endlessgeneration.party.left_run", p.getDisplayName()));
        }
        if (run.activeMembers().isEmpty()) endRun(server, data, run);
        else EndlessGeneration.LOGGER.info("{} left the run of {} ({})", member, run.player, reason == null ? "died" : reason);
    }

    /** Members of the run who are online, in the dungeon and playing (not spectating). */
    private static List<ServerPlayer> activeOnline(MinecraftServer server, Run run) {
        List<ServerPlayer> out = new java.util.ArrayList<>();
        for (UUID m : run.activeMembers()) {
            ServerPlayer p = server.getPlayerList().getPlayer(m);
            if (p != null && p.isAlive() && p.level().dimension() == EndlessGeneration.DUNGEON) out.add(p);
        }
        return out;
    }

    /** Every member of the run who is online. */
    private static List<ServerPlayer> online(MinecraftServer server, Run run) {
        List<ServerPlayer> out = new java.util.ArrayList<>();
        for (UUID m : run.members) {
            ServerPlayer p = server.getPlayerList().getPlayer(m);
            if (p != null) out.add(p);
        }
        return out;
    }

    private static void tellRun(MinecraftServer server, Run run, Component message) {
        for (ServerPlayer p : online(server, run)) p.sendSystemMessage(message);
    }

    private static void sendHome(ServerPlayer player, DungeonData data) {
        goHome(player, data);
        Refill.apply(player);
    }

    private static void goHome(ServerPlayer player, DungeonData data) {
        MinecraftServer server = player.getServer();
        if (Config.RETURN_TO_START_POINT.get()) {
            DungeonData.ReturnPoint rp = data.returnPoints.get(player.getUUID());
            ServerLevel level = rp == null ? null : server.getLevel(rp.dimension());
            if (level != null && level.dimension() != EndlessGeneration.DUNGEON) {
                player.teleportTo(level, rp.pos().x, rp.pos().y, rp.pos().z, rp.yRot(), rp.xRot());
                return;
            }
        }
        // Bed or respawn anchor, like respawning (an anchor is not used up by this).
        BlockPos bed = player.getRespawnPosition();
        ServerLevel bedLevel = bed == null ? null : server.getLevel(player.getRespawnDimension());
        if (bedLevel != null && bedLevel.dimension() != EndlessGeneration.DUNGEON) {
            java.util.Optional<net.minecraft.world.phys.Vec3> spot = net.minecraft.world.entity.player.Player
                    .findRespawnPositionAndUseSpawnBlock(bedLevel, bed, player.getRespawnAngle(), player.isRespawnForced(), true);
            if (spot.isPresent()) {
                net.minecraft.world.phys.Vec3 v = spot.get();
                player.teleportTo(bedLevel, v.x, v.y, v.z, player.getRespawnAngle(), 0);
                return;
            }
            // Same message as when respawning with a missing or blocked bed.
            player.displayClientMessage(Component.translatable("block.minecraft.spawn.not_valid"), false);
        }
        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, overworld.getSharedSpawnAngle(), 0);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        DungeonData data = DungeonData.get(player.getServer());
        Run run = data.runs.get(player.getUUID());
        if (run == null || run.spectating.containsKey(player.getUUID())) return;
        if (Config.KEEP_INVENTORY.get()) {
            DEATHS.put(player.getUUID(), new DeathSnapshot(player.getInventory().save(new ListTag()),
                    player.experienceLevel, player.experienceProgress, player.totalExperience));
        }
        REFILL_ON_RESPAWN.add(player.getUUID());
        MinecraftForge.EVENT_BUS.post(new DungeonRunEvent.Died(player, run.floor));
        boolean othersPlaying = activeOnline(player.getServer(), run).stream().anyMatch(p -> p != player);
        if (othersPlaying) {
            // Co-op: watch until the others beat the boss, then come back on the next floor.
            run.spectating.put(player.getUUID(), player.gameMode.getGameModeForPlayer().getName());
            data.setDirty();
            player.sendSystemMessage(Component.translatable("endlessgeneration.party.died_spectate"));
            for (ServerPlayer o : online(player.getServer(), run))
                if (o != player) o.sendSystemMessage(Component.translatable("endlessgeneration.party.member_died", player.getDisplayName()));
            return;
        }
        player.sendSystemMessage(Component.translatable("endlessgeneration.end.death", run.floor, run.deepest));
        leaveRun(data, run, player.getUUID(), null, false);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && DEATHS.containsKey(p.getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onXpDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && DEATHS.containsKey(p.getUUID())) event.setCanceled(true);
    }

    private static final java.util.Set<java.util.UUID> REFILL_ON_RESPAWN = new java.util.HashSet<>();

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (REFILL_ON_RESPAWN.remove(p.getUUID())) Refill.apply(p);
        DungeonData data = DungeonData.get(p.getServer());
        Run run = data.runs.get(p.getUUID());
        if (run == null || !run.spectating.containsKey(p.getUUID())) return;
        if (run.seenFloor.getOrDefault(p.getUUID(), run.floor) < run.floor) {   // the others went down meanwhile
            comeBack(p, run);
            data.setDirty();
            return;
        }
        List<ServerPlayer> playing = activeOnline(p.getServer(), run);
        if (playing.isEmpty()) {   // the others gave up or left while this one was on the death screen
            leaveRun(data, run, p.getUUID(), DungeonRunEvent.Left.Reason.RUN_OVER, true);
            return;
        }
        spectate(p, playing.get(0));
    }

    private static void spectate(ServerPlayer p, ServerPlayer target) {
        p.setGameMode(GameType.SPECTATOR);
        p.teleportTo(target.serverLevel(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
        p.setCamera(target);
        WATCHING.put(p.getUUID(), target.getUUID());
    }

    /** Dead co-op members: who their camera follows. */
    private static final Map<UUID, UUID> WATCHING = new HashMap<>();
    private static final java.util.Set<UUID> SNEAK_HELD = new java.util.HashSet<>();

    /**
     * Dead co-op members can only watch a teammate who's still playing, through that teammate's eyes; they can't fly
     * around on their own. Sneaking (which would leave the camera) switches to the next teammate instead.
     */
    @SubscribeEvent
    public static void lockSpectators(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || !p.isSpectator()) return;
        if (p.level().dimension() != EndlessGeneration.DUNGEON || COMING_BACK.containsKey(p.getUUID())) return;
        Run run = DungeonData.get(p.getServer()).runs.get(p.getUUID());
        if (run == null || !run.spectating.containsKey(p.getUUID())) return;
        List<ServerPlayer> playing = activeOnline(p.getServer(), run);
        List<UUID> ids = playing.stream().map(ServerPlayer::getUUID).toList();
        boolean left = p.getCamera() == p;   // pressed sneak, or a teleport reset the camera
        // One switch per sneak press: holding it would otherwise leave the camera again every tick.
        boolean press = left && p.isShiftKeyDown() && SNEAK_HELD.add(p.getUUID());
        if (!p.isShiftKeyDown()) SNEAK_HELD.remove(p.getUUID());
        UUID was = WATCHING.get(p.getUUID());
        UUID want = SpectateRules.target(ids, was, press);
        if (want == null) return;
        ServerPlayer target = playing.get(ids.indexOf(want));
        if (p.getCamera() != target) {
            if (p.level() != target.level() || p.distanceToSqr(target) > 64 * 64)
                p.teleportTo(target.serverLevel(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
            p.setCamera(target);
        }
        WATCHING.put(p.getUUID(), want);
    }

    /** Respawn: give back what they had (only when keepInventoryOnDeath is on). Respawning itself sends them home. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        DeathSnapshot snap = DEATHS.remove(event.getOriginal().getUUID());
        if (snap == null) return;
        Player p = event.getEntity();
        p.getInventory().load(snap.inventory());
        p.experienceLevel = snap.xpLevel();
        p.experienceProgress = snap.xpProgress();
        p.totalExperience = snap.xpTotal();
    }

    /**
     * Leaving the game (or a crash) doesn't end the run: the rooms stay, and the player carries on where they were
     * next time they join.
     */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        DungeonData data = DungeonData.get(player.getServer());
        Run run = data.runs.get(player.getUUID());
        boolean inDungeon = player.level().dimension() == EndlessGeneration.DUNGEON;
        // Worlds from older versions may still have "your run ended while you were away" notes.
        boolean tell = data.endedWhileAway.remove(player.getUUID());
        if (tell) data.setDirty();

        String mode = run == null ? data.restoreModes.remove(player.getUUID()) : null;
        if (mode != null) {
            player.setGameMode(GameType.byName(mode, GameType.SURVIVAL));
            data.setDirty();
        }

        if (run != null && inDungeon) {
            int deepest = run.deepest, floor = run.floor;
            player.getServer().execute(() -> {
                player.sendSystemMessage(Component.translatable("endlessgeneration.resume", floor, deepest));
                // The party went down while this player was away: bring them to the floor they're on now.
                if (run.seenFloor.getOrDefault(player.getUUID(), run.floor) < run.floor) {
                    if (run.spectating.containsKey(player.getUUID())) comeBack(player, run);
                    else arrive(player, run);
                    data.setDirty();
                } else if (run.spectating.containsKey(player.getUUID()) && !COMING_BACK.containsKey(player.getUUID())) {
                    List<ServerPlayer> playing = activeOnline(player.getServer(), run);
                    if (!playing.isEmpty()) spectate(player, playing.get(0));
                } else {
                    // The party went into the walled-up boss room while this player was away: bring them in too.
                    Run.PlacedRoom boss = bossRoom(run);
                    if (boss != null && boss.bossState >= 1 && boss.bossEntry != null) {
                        Run.PlacedRoom at = run.roomAt(Math.floorDiv(player.getBlockX(), RoomLibrary.CELL), Math.floorDiv(player.getBlockZ(), RoomLibrary.CELL));
                        if (at != boss && (at == null || !at.type.equals("exit"))) {
                            BlockPos in = boss.bossEntry;
                            player.teleportTo((ServerLevel) player.level(), in.getX() + 0.5, in.getY(), in.getZ() + 0.5, player.getYRot(), 0);
                        }
                    }
                }
            });
            return;
        }
        // has a run but somehow isn't in the dungeon: it can't be carried on
        if (run != null) leaveRun(data, run, player.getUUID(), DungeonRunEvent.Left.Reason.LEFT_DUNGEON, false);
        if (inDungeon || tell) {
            player.getServer().execute(() -> {
                if (player.level().dimension() == EndlessGeneration.DUNGEON) sendHome(player, data);
                if (tell) player.sendSystemMessage(Component.translatable("endlessgeneration.end.left"));
            });
        }
    }

    /** Leaving the dungeon any other way (e.g. /tp, a portal) also ends the run. */
    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom() != EndlessGeneration.DUNGEON || !(event.getEntity() instanceof ServerPlayer player)) return;
        DungeonData data = DungeonData.get(player.getServer());
        Run run = data.runs.get(player.getUUID());
        // Spectators (dead party members) come back into the dungeon after respawning; that's not leaving.
        if (run != null && !run.spectating.containsKey(player.getUUID()))
            leaveRun(data, run, player.getUUID(), DungeonRunEvent.Left.Reason.LEFT_DUNGEON, false);
    }

    // ------------------------------------------------------------------ beds

    /**
     * Beds and respawn anchors would explode in the dungeon (like beds in the Nether), so just stop them being used.
     * Runs on both sides so the client doesn't play the swing.
     */
    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().dimension().equals(EndlessGeneration.DUNGEON)) return;
        Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (!(block instanceof net.minecraft.world.level.block.BedBlock) && !(block instanceof net.minecraft.world.level.block.RespawnAnchorBlock)) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        if (!event.getLevel().isClientSide())
            event.getEntity().displayClientMessage(Component.translatable("endlessgeneration.no_sleep"), true);
    }

    // ------------------------------------------------------------------ every tick

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 5 != 0) return;
        DungeonData data = DungeonData.get(server);
        ServerLevel dungeon = server.getLevel(EndlessGeneration.DUNGEON);
        if (dungeon == null) return;

        if (!data.pendingClear.isEmpty()) clearPending(server, data, Config.CLEAR_ROOMS_PER_TICK.get());
        startPadTick(server, data);
        finishComingBack(server, data);

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Run r = data.runs.get(p.getUUID());
            boolean inRun = r != null && r.isActive(p.getUUID()) && p.level() == dungeon;
            FloorLuck.apply(p, inRun ? RoomRules.luck(r.floor, Config.LUCK_PER_FLOOR.get()) : 0);
        }

        // The pads, once per run (before rooms are built, so a floor change happens before anything else this tick).
        java.util.Set<Run> runs = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (ServerPlayer p : dungeon.players()) {
            Run r = data.runs.get(p.getUUID());
            if (r != null && r.isActive(p.getUUID())) runs.add(r);
        }
        for (Run r : runs) if (padTick(dungeon, data, r)) data.setDirty();
        if (server.getTickCount() % 20 == 0) for (Run r : runs) if (ChallengeRoom.tick(dungeon, r)) data.setDirty();

        List<RoomLibrary.RoomTemplate> library = null;
        for (ServerPlayer player : dungeon.players()) {
            Run run = data.runs.get(player.getUUID());
            if (run == null || !run.isActive(player.getUUID())) continue;
            Run.PlacedRoom room = run.roomAt(Math.floorDiv(player.getBlockX(), RoomLibrary.CELL), Math.floorDiv(player.getBlockZ(), RoomLibrary.CELL));
            if (room == null) continue;
            if (!room.visited) {
                room.visited = true;
                data.setDirty();
            }
            if (room.depth > run.deepest) {
                run.deepest = room.depth;
                data.setDirty();
            }
            bossTick(dungeon, data, run, room, player);
            // Build the room the player is in, plus the rooms one door further, so they never see the void.
            List<Run.PlacedRoom> toExpand = new java.util.ArrayList<>();
            if (!room.expanded) toExpand.add(room);
            for (Run.Door door : room.doors) {
                Run.PlacedRoom next = run.roomAt(door.nextCellX(), door.nextCellZ());
                if (next != null && !next.expanded && next != room) toExpand.add(next);
            }
            if (!toExpand.isEmpty()) {
                if (library == null) library = RoomLibrary.load(server);
                for (Run.PlacedRoom r : toExpand) Planner.expand(dungeon, run, r, library);
                // The doors just built may lead to more rooms that need building.
                for (Run.Door door : room.doors) {
                    Run.PlacedRoom next = run.roomAt(door.nextCellX(), door.nextCellZ());
                    if (next != null && !next.expanded) Planner.expand(dungeon, run, next, library);
                }
                data.setDirty();
            }
        }
    }

    // ------------------------------------------------------------------ floors and bosses

    private static Run.PlacedRoom bossRoom(Run run) {
        Run.PlacedRoom room = null;
        for (Run.PlacedRoom r : run.rooms) if (r.boss) room = r;
        return room;
    }

    /**
     * The floor's boss room: starts the fight when a player walks in (boss rooms without a pad, see {@link #padTick})
     * and opens the way down once every boss mob is dead.
     */
    private static void bossTick(ServerLevel level, DungeonData data, Run run, Run.PlacedRoom here, ServerPlayer player) {
        Run.PlacedRoom room = bossRoom(run);
        if (room == null) return;
        if (room.bossState == 0 && room.bossPad == null && room == here && (!Config.LOCK_BOSS_ROOM.get() || clearOfDoors(room, player))) {
            // The whole party fights the boss: bring the others in before the doors close.
            for (ServerPlayer o : activeOnline(level.getServer(), run))
                if (o != player && run.roomAt(Math.floorDiv(o.getBlockX(), RoomLibrary.CELL), Math.floorDiv(o.getBlockZ(), RoomLibrary.CELL)) != room)
                    o.teleportTo(level, player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
            startFight(level, run, room, player);
            data.setDirty();
        }
        if (room.bossState == 1 && room.bossMobs.stream().allMatch(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        })) {
            room.bossState = 2;
            BlockState exit = exitBlock();
            // The way down is in the exit room, built with the boss room and walled off until now, so nobody can
            // already be standing on it.
            Run.PlacedRoom exitRoom = Planner.openExit(level, run, room, RoomLibrary.load(level.getServer()));
            BlockPos pad = exitPad(exitRoom != null ? exitRoom : room);
            for (int dx = 0; dx <= 1; dx++)
                for (int dz = 0; dz <= 1; dz++) level.setBlock(pad.offset(dx, 0, dz), exit, Block.UPDATE_ALL);
            // No exit room: it appeared in the boss room, so whoever is on it has to step off and back on.
            if (exitRoom == null)
                for (ServerPlayer o : activeOnline(level.getServer(), run))
                    if (onPad(o, pad)) STEP_OFF_FIRST.add(o.getUUID());
            tellRun(level.getServer(), run, Component.translatable(exitRoom != null ? "endlessgeneration.boss.dead_exit" : "endlessgeneration.boss.dead",
                    exit.getBlock().getName().getString().toLowerCase(java.util.Locale.ROOT), run.floor + 1));
            data.setDirty();
        }
    }

    private static void startFight(ServerLevel level, Run run, Run.PlacedRoom room, ServerPlayer player) {
        if (Config.LOCK_BOSS_ROOM.get()) {
            lockRoom(level, room);
            tellRun(level.getServer(), run, Component.translatable("endlessgeneration.boss.locked"));
        }
        wakeBoss(level, run, room, player);
    }

    /**
     * The pads: before the fight, the one outside the boss room takes the party in; after it, the way down takes them
     * to the next floor. Either works at once with every member still playing on it, or after padWaitSeconds with
     * half or more on it. Called once per run every 5 ticks. Returns true if anything changed.
     */
    private static boolean padTick(ServerLevel level, DungeonData data, Run run) {
        Run.PlacedRoom room = bossRoom(run);
        boolean toBoss = room != null && room.bossState == 0 && room.bossPad != null && room.bossEntry != null;
        boolean down = room != null && room.bossState == 2;
        if (!toBoss && !down) {
            if (run.padWait == 0) return false;
            run.padWait = 0;
            return true;
        }
        BlockPos pad = toBoss ? room.bossPad : exitPad(exitRoom(run, room));
        java.util.function.Predicate<ServerPlayer> on = o -> onPad(o, pad);
        List<ServerPlayer> playing = activeOnline(level.getServer(), run);
        if (playing.isEmpty()) return false;
        // Everyone still playing counts, offline members too (kick them with /party kick if they're not coming back).
        int total = run.activeMembers().size();
        for (ServerPlayer o : playing) if (!on.test(o)) STEP_OFF_FIRST.remove(o.getUUID());
        int standing = (int) playing.stream().filter(o -> on.test(o) && !STEP_OFF_FIRST.contains(o.getUUID())).count();
        int need = Config.PAD_WAIT_SECONDS.get() * 20, waited = run.padWait;
        String key = toBoss ? "endlessgeneration.pad.boss." : "endlessgeneration.pad.exit.";
        switch (RoomRules.pad(standing, total, waited, need)) {
            case IDLE -> {
                boolean was = run.padWait != 0;
                run.padWait = 0;
                if (standing > 0) {
                    Component msg = Component.translatable(key + "need", standing, total, Config.PAD_WAIT_SECONDS.get());
                    for (ServerPlayer o : playing) o.displayClientMessage(msg, true);
                }
                return was;
            }
            case COUNTING -> {
                run.padWait = waited + 5;
                int left = (need - waited + 19) / 20;
                Component msg = Component.translatable(key + "counting", standing, total, left);
                for (ServerPlayer o : playing) o.displayClientMessage(msg, true);
                return true;
            }
            default -> {
                run.padWait = 0;
                if (toBoss) {
                    // Everyone still playing goes in, wherever they are, facing into the room.
                    BlockPos in = room.bossEntry;
                    BlockPos mid = roomCentre(room);
                    float yaw = (float) (Math.toDegrees(Math.atan2(-(mid.getX() - in.getX()), mid.getZ() - in.getZ())));
                    for (ServerPlayer o : playing) o.teleportTo(level, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, yaw, 0);
                    startFight(level, run, room, playing.get(0));
                } else {
                    nextFloor(level, data, run, playing.get(0));
                }
                return true;
            }
        }
    }

    /** Players who were standing where the way down appeared: they have to step off it once before it takes them. */
    private static final java.util.Set<UUID> STEP_OFF_FIRST = new java.util.HashSet<>();

    /** Standing on the 2x2 pad (the boss pad or the way down) whose smallest-x, smallest-z block is {@code corner}. */
    private static boolean onPad(ServerPlayer p, BlockPos corner) {
        return p.onGround() && BossPad.on(p.getBlockX(), p.getBlockZ(), new int[] {corner.getX(), corner.getZ()})
                && p.getY() < corner.getY() + 1.5;
    }

    /** The smallest-x, smallest-z block of the 2x2 way down in the middle of {@code room}. */
    private static BlockPos exitPad(Run.PlacedRoom room) {
        int[] c = BossPad.middle(room.box.minX(), room.box.maxX(), room.box.minZ(), room.box.maxZ());
        return new BlockPos(c[0], room.box.minY(), c[1]);
    }

    /** Where the way down is: the floor's exit room, or the boss room itself if there's none. */
    private static Run.PlacedRoom exitRoom(Run run, Run.PlacedRoom boss) {
        for (Run.PlacedRoom r : run.rooms) if (r.type.equals("exit")) return r;
        return boss;
    }

    /** True once the player is well inside the room, so walling up the doorways can't trap them in the wall. */
    private static boolean clearOfDoors(Run.PlacedRoom room, ServerPlayer player) {
        for (Run.Door door : room.doors) {
            double dx = player.getX() - (door.pos().getX() + 0.5), dz = player.getZ() - (door.pos().getZ() + 0.5);
            if (dx * dx + dz * dz < 3.5 * 3.5) return false;
        }
        return true;
    }

    /** Walls up every doorway of the room (doorways that already lead nowhere are already walled up). */
    private static void lockRoom(ServerLevel level, Run.PlacedRoom room) {
        for (Run.Door door : room.doors) {
            Planner.seal(level, door);
            level.playSound(null, door.pos().above(), net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.6f);
        }
    }

    private static void wakeBoss(ServerLevel level, Run run, Run.PlacedRoom room, ServerPlayer player) {
        room.bossState = 1; // mobs saved in the boss room are already in bossMobs (Planner.placeBoss)
        BlockPos centre = roomCentre(room);
        for (String name : Config.BOSS_MOBS.get()) {
            var type = net.minecraft.world.entity.EntityType.byString(name);
            Entity e = type.map(t -> t.create(level)).orElse(null);
            if (e == null) {
                EndlessGeneration.LOGGER.warn("Boss mob '{}' (config bossMobs) doesn't exist", name);
                continue;
            }
            e.moveTo(centre.getX() + 0.5, centre.getY() + 2, centre.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0);
            if (e instanceof net.minecraft.world.entity.Mob mob) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(centre), net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
                mob.setPersistenceRequired();
                RoomMobs.tag(mob, run);
                RoomMobs.makeBoss(mob, run.floor);
            }
            level.addFreshEntity(e);
            room.bossMobs.add(e.getUUID());
        }
        tellRun(level.getServer(), run, Component.translatable("endlessgeneration.boss.awake", run.floor));
    }

    /** Builds the next floor in the player's other area, takes them there and queues the old floor to be cleared. */
    private static void nextFloor(ServerLevel level, DungeonData data, Run run, ServerPlayer player) {
        for (Run.PlacedRoom r : run.rooms) data.pendingClear.add(r.box);
        int area = 1 - run.area;
        clearArea(level, data, run.slot, area); // normally long gone already
        run.beginFloor(run.floor + 1, area, level.getRandom().nextLong());
        List<RoomLibrary.RoomTemplate> library = RoomLibrary.load(level.getServer());
        BlockPos spawn = Planner.startRun(level, run, library);
        Run.PlacedRoom start = run.rooms.get(0);
        Planner.expand(level, run, start, library);
        start.visited = true;
        run.spawn = spawn;
        // Everyone online comes along, the dead too (back in their game mode). Offline members follow when they join.
        for (ServerPlayer p : online(level.getServer(), run)) {
            if (run.spectating.containsKey(p.getUUID())) {
                if (!p.isDeadOrDying()) comeBack(p, run);   // on the death screen: respawning brings them here
                continue;
            }
            arrive(p, run);
        }
        data.setDirty();
        EndlessGeneration.LOGGER.info("{} went down to floor {}", player.getGameProfile().getName(), run.floor);
    }

    /**
     * A dead member comes back on the new floor. They're moved there while still spectating and get their game mode
     * back a second later: switched back straight away, they'd fall through the floor before its blocks reach them.
     */
    private static void comeBack(ServerPlayer p, Run run) {
        if (p.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) p.setGameMode(GameType.SPECTATOR);
        p.setCamera(p);   // stop following a teammate, or the camera would pull them back
        WATCHING.remove(p.getUUID());
        arrive(p, run);
        COMING_BACK.put(p.getUUID(), p.getServer().getTickCount() + 20);
    }

    /** Dead members moved to a new floor, still spectating: when (server tick) to give them their game mode back. */
    private static final Map<UUID, Integer> COMING_BACK = new HashMap<>();

    private static void finishComingBack(MinecraftServer server, DungeonData data) {
        if (COMING_BACK.isEmpty()) return;
        var it = COMING_BACK.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            ServerPlayer now = server.getPlayerList().getPlayer(e.getKey());
            if (e.getValue() > server.getTickCount() || now == null) continue;   // offline: when they're back
            it.remove();
            Run run = data.runs.get(e.getKey());
            String mode = run == null ? null : run.spectating.get(e.getKey());
            if (mode == null) continue;
            run.spectating.remove(e.getKey());
            now.setGameMode(GameType.byName(mode, GameType.SURVIVAL));
            ServerLevel level = server.getLevel(EndlessGeneration.DUNGEON);
            now.teleportTo(level, run.spawn.getX() + 0.5, run.spawn.getY(), run.spawn.getZ() + 0.5, now.getYRot(), 0);
            Refill.apply(now);
            data.setDirty();
        }
    }

    /** Brings a member to the start of the run's current floor, refilled, and tells add-ons the floor was cleared. */
    private static void arrive(ServerPlayer p, Run run) {
        ServerLevel level = p.getServer().getLevel(EndlessGeneration.DUNGEON);
        Downed.clear(p);   // down when the party went down: up again on the new floor
        p.teleportTo(level, run.spawn.getX() + 0.5, run.spawn.getY(), run.spawn.getZ() + 0.5, p.getYRot(), 0);
        Refill.apply(p);
        showFloor(p, run);
        run.seenFloor.put(p.getUUID(), run.floor);
        MinecraftForge.EVENT_BUS.post(new DungeonRunEvent.FloorCleared(p, run.floor));
    }

    private static void showFloor(ServerPlayer player, Run run) {
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                Component.translatable("endlessgeneration.floor.title", run.floor)));
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                Component.translatable("endlessgeneration.floor.subtitle")));
    }

    private static BlockPos roomCentre(Run.PlacedRoom room) {
        return new BlockPos((room.box.minX() + room.box.maxX()) / 2, room.box.minY(), (room.box.minZ() + room.box.maxZ()) / 2);
    }

    private static BlockState exitBlock() {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(Config.EXIT_BLOCK.get());
        Block block = id == null ? Blocks.AIR : net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id);
        return (block == Blocks.AIR ? Blocks.CRYING_OBSIDIAN : block).defaultBlockState();
    }

    // ------------------------------------------------------------------ leftovers

    /**
     * When a floor is cleared, mobs in chunks that aren't loaded at that moment can't be removed. They'd come back
     * when the chunk loads again (in a later run that reuses the space), so they're removed as they load instead:
     * any room mob from a floor that no longer exists, and (for worlds from before 1.6.1, whose mobs aren't marked)
     * any hostile mob that isn't inside a room of a current run.
     */
    @SubscribeEvent
    public static void onEntityLoad(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || event.getLevel().isClientSide()
                || event.getLevel().dimension() != EndlessGeneration.DUNGEON
                || !(event.getEntity() instanceof net.minecraft.world.entity.Mob mob)) return;
        DungeonData data = DungeonData.get(event.getLevel().getServer());
        net.minecraft.nbt.CompoundTag tag = mob.getPersistentData();
        boolean leftover;
        if (tag.contains(EndlessGeneration.MOB_RUN)) {
            long seed = tag.getLong(EndlessGeneration.MOB_RUN);
            leftover = data.runs.values().stream().noneMatch(r -> r.seed == seed);
        } else {
            int cx = Math.floorDiv(mob.getBlockX(), RoomLibrary.CELL), cz = Math.floorDiv(mob.getBlockZ(), RoomLibrary.CELL);
            leftover = mob instanceof net.minecraft.world.entity.monster.Enemy
                    && data.runs.values().stream().noneMatch(r -> r.roomAt(cx, cz) != null);
        }
        if (leftover) event.setCanceled(true);
    }

    // ------------------------------------------------------------------ protection

    @SubscribeEvent
    public static void onExplosion(net.minecraftforge.event.level.ExplosionEvent.Detonate event) {
        if (event.getLevel().dimension() == EndlessGeneration.DUNGEON && Config.PROTECT_ROOMS.get()) event.getAffectedBlocks().clear();
    }

    @SubscribeEvent
    public static void onMobBreakBlock(net.minecraftforge.event.entity.living.LivingDestroyBlockEvent event) {
        if (event.getEntity().level().dimension() == EndlessGeneration.DUNGEON && Config.PROTECT_ROOMS.get()) event.setCanceled(true);
    }

    // ------------------------------------------------------------------ clearing

    /** Block area (x and z) one of a player's two floor areas can use. */
    private static BoundingBox areaBounds(int slot, int area) {
        int half = Run.AREA_SPACING / 2 * RoomLibrary.CELL;
        int x = Run.originCellX(slot) * RoomLibrary.CELL, z = area * Run.AREA_SPACING * RoomLibrary.CELL;
        return new BoundingBox(x - half, Integer.MIN_VALUE / 2, z - half, x + half, Integer.MAX_VALUE / 2, z + half);
    }

    private static int pendingIn(DungeonData data, int slot, int area) {
        BoundingBox bounds = areaBounds(slot, area);
        int n = 0;
        for (BoundingBox box : data.pendingClear) if (box.intersects(bounds)) n++;
        return n;
    }

    /** Clears, right now, every queued room in one of a player's areas. Returns how many there were. */
    private static int clearArea(ServerLevel level, DungeonData data, int slot, int area) {
        BoundingBox bounds = areaBounds(slot, area);
        List<BoundingBox> boxes = data.pendingClear.stream().filter(b -> b.intersects(bounds)).toList();
        for (BoundingBox box : boxes) {
            data.pendingClear.remove(box);
            clearBox(level, box);
        }
        if (!boxes.isEmpty()) data.setDirty();
        return boxes.size();
    }

    /** Turns up to {@code maxRooms} queued rooms back into air, removing their mobs and items too. */
    private static void clearPending(MinecraftServer server, DungeonData data, int maxRooms) {
        ServerLevel level = server.getLevel(EndlessGeneration.DUNGEON);
        if (level == null) return;
        for (int n = 0; n < maxRooms && !data.pendingClear.isEmpty(); n++) {
            clearBox(level, data.pendingClear.poll());
            data.setDirty();
        }
    }

    private static void clearBox(ServerLevel level, BoundingBox box) {
        Planner.clearBlocks(level, box);
        AABB area = new AABB(box.minX(), box.minY() - 8, box.minZ(), box.maxX() + 1, box.maxY() + 8, box.maxZ() + 1);
        for (Entity e : level.getEntitiesOfClass(Entity.class, area, e -> !(e instanceof Player))) e.discard();
    }

    /** Party members can't hurt each other (partyFriendlyFire): the attacker is whoever caused it, so arrows count too. */
    /** Mobs from spawners are marked, so loot tables and add-ons can leave them out (no bonus drops for farming). */
    @SubscribeEvent
    public static void onSpawnerMob(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn e) {
        if (e.getSpawnType() == net.minecraft.world.entity.MobSpawnType.SPAWNER) {
            MobFlags.markNoReward(e.getEntity().getPersistentData());
        }
    }

    /**
     * Dungeon mobs hit harder or softer for the party's size (config soloDamage / damagePerExtraPlayer); arrows too.
     * A mob whose max health hit Minecraft's cap takes less damage instead.
     */
    @SubscribeEvent
    public static void onDungeonMobHurts(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        double f = RoomMobs.partyDamage(e.getSource().getEntity());
        if (f != 1) e.setAmount((float) (e.getAmount() * f));
        var victim = e.getEntity().getPersistentData();
        if (victim.contains(EndlessGeneration.MOB_DAMAGE_TAKEN))   // tougher than the health cap allows
            e.setAmount((float) (e.getAmount() * victim.getDouble(EndlessGeneration.MOB_DAMAGE_TAKEN)));
    }

    /** A boss hits as hard as its floor allows (config bossDamage*). Covers its projectiles and summons' owner too. */
    @SubscribeEvent
    public static void onBossHurts(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        Entity attacker = e.getSource().getEntity();
        if (attacker == null) return;
        var data = attacker.getPersistentData();
        if (!data.getBoolean(EndlessGeneration.MOB_BOSS)) return;
        e.setAmount((float) (e.getAmount() * BossScaling.damage(data.getInt(EndlessGeneration.MOB_FLOOR),
                Config.BOSS_DAMAGE_FLOOR1.get(), Config.BOSS_DAMAGE_PER_FLOOR.get())));
    }

    @SubscribeEvent
    public static void onFriendlyFire(LivingAttackEvent e) {
        if (Config.PARTY_FRIENDLY_FIRE.get() || !(e.getEntity() instanceof ServerPlayer target)) return;
        if (!(e.getSource().getEntity() instanceof Player attacker)) return;
        if (DungeonData.get(target.getServer()).parties.sameParty(attacker.getUUID(), target.getUUID())) e.setCanceled(true);
    }
}
