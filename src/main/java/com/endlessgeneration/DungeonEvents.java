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
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.TickEvent;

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
    }

    private static int start(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        long t0 = System.nanoTime();
        MinecraftServer server = ctx.getSource().getServer();
        DungeonData data = DungeonData.get(server);
        if (data.runs.containsKey(player.getUUID())) {
            ctx.getSource().sendFailure(Component.translatable("endlessgeneration.start.already"));
            return 0;
        }
        ServerLevel dungeon = server.getLevel(EndlessGeneration.DUNGEON);
        List<RoomLibrary.RoomTemplate> library = RoomLibrary.load(server);
        if (dungeon == null || library.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("endlessgeneration.start.no_rooms"));
            return 0;
        }
        // Every run of this player reuses the same spot, so anything left from a previous run is cleared first.
        long tLib = System.nanoTime();
        int pending = data.pendingClear.size();
        clearPending(server, data, Integer.MAX_VALUE);
        long tClear = System.nanoTime();

        Run run = new Run(player.getUUID(), data.slotFor(player.getUUID()), dungeon.getRandom().nextLong());
        BlockPos spawn;
        try {
            spawn = Planner.startRun(dungeon, run, library);
        } catch (Exception e) {
            EndlessGeneration.LOGGER.error("Could not start a run", e);
            ctx.getSource().sendFailure(Component.translatable("endlessgeneration.start.no_start"));
            return 0;
        }
        data.runs.put(player.getUUID(), run);
        data.returnPoints.put(player.getUUID(), new DungeonData.ReturnPoint(
                player.level().dimension(), player.position(), player.getYRot(), player.getXRot()));
        data.setDirty();

        // Build the rooms behind the start room's doors before the player arrives. The rooms past
        // those are built by the tick handler right after, which keeps the start quick.
        Run.PlacedRoom startRoom = run.rooms.get(0);
        Planner.expand(dungeon, run, startRoom, library);
        long tBuild = System.nanoTime();
        player.teleportTo(dungeon, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot(), 0);
        startRoom.visited = true;
        long tEnd = System.nanoTime();
        EndlessGeneration.LOGGER.info("Started a run for {} in {} ms (rooms list {} ms, clearing {} old rooms {} ms, building {} rooms {} ms, teleport {} ms)",
                player.getGameProfile().getName(), (tEnd - t0) / 1_000_000, (tLib - t0) / 1_000_000, pending,
                (tClear - tLib) / 1_000_000, run.rooms.size(), (tBuild - tClear) / 1_000_000, (tEnd - tBuild) / 1_000_000);
        ctx.getSource().sendSuccess(() -> Component.translatable("endlessgeneration.start.ok"), false);
        return 1;
    }

    private static int giveUp(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        DungeonData data = DungeonData.get(ctx.getSource().getServer());
        Run run = data.runs.get(player.getUUID());
        if (run == null) {
            ctx.getSource().sendFailure(Component.translatable("endlessgeneration.giveup.none"));
            return 0;
        }
        int deepest = run.deepest;
        endRun(data, run);
        sendHome(player, data);
        ctx.getSource().sendSuccess(() -> Component.translatable("endlessgeneration.giveup.ok", deepest), false);
        return 1;
    }

    // ------------------------------------------------------------------ run lifecycle

    /** Ends a run: its rooms are queued to be cleared back to air. */
    private static void endRun(DungeonData data, Run run) {
        data.runs.remove(run.player);
        for (Run.PlacedRoom room : run.rooms) data.pendingClear.add(room.box);
        data.setDirty();
        EndlessGeneration.LOGGER.info("Run of {} ended at depth {}", run.player, run.deepest);
    }

    private static void sendHome(ServerPlayer player, DungeonData data) {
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
        if (run == null) return;
        if (Config.KEEP_INVENTORY.get()) {
            DEATHS.put(player.getUUID(), new DeathSnapshot(player.getInventory().save(new ListTag()),
                    player.experienceLevel, player.experienceProgress, player.totalExperience));
        }
        player.sendSystemMessage(Component.translatable("endlessgeneration.end.death", run.deepest));
        endRun(data, run);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && DEATHS.containsKey(p.getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onXpDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && DEATHS.containsKey(p.getUUID())) event.setCanceled(true);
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

        if (run != null && inDungeon) {
            int deepest = run.deepest;
            player.getServer().execute(() -> player.sendSystemMessage(Component.translatable("endlessgeneration.resume", deepest)));
            return;
        }
        if (run != null) endRun(data, run); // has a run but somehow isn't in the dungeon: it can't be carried on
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
        if (run != null) endRun(data, run);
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

        List<RoomLibrary.RoomTemplate> library = null;
        for (ServerPlayer player : dungeon.players()) {
            Run run = data.runs.get(player.getUUID());
            if (run == null) continue;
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

    /** Turns up to {@code maxRooms} queued rooms back into air, removing their mobs and items too. */
    private static void clearPending(MinecraftServer server, DungeonData data, int maxRooms) {
        ServerLevel level = server.getLevel(EndlessGeneration.DUNGEON);
        if (level == null) return;
        for (int n = 0; n < maxRooms && !data.pendingClear.isEmpty(); n++) {
            BoundingBox box = data.pendingClear.poll();
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++)
                    level.getChunk(cx, cz); // loads the chunk if needed
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (level.getBlockState(pos).isAir()) continue;
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof Container c) c.clearContent(); // so chests don't spill their items
                level.setBlock(pos, AIR, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            AABB area = new AABB(box.minX(), box.minY() - 8, box.minZ(), box.maxX() + 1, box.maxY() + 8, box.maxZ() + 1);
            for (Entity e : level.getEntitiesOfClass(Entity.class, area, e -> !(e instanceof Player))) e.discard();
            data.setDirty();
        }
    }
}
