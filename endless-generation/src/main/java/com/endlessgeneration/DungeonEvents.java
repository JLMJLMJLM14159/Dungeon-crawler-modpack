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
        // Every run of this player reuses the same two areas. Use one that has nothing left to clear if possible;
        // otherwise what's left of an old run there is cleared first.
        long tLib = System.nanoTime();
        int slot = data.slotFor(player.getUUID());
        int area = pendingIn(data, slot, 0) <= pendingIn(data, slot, 1) ? 0 : 1;
        int pending = clearArea(dungeon, data, slot, area);
        long tClear = System.nanoTime();

        Run run = new Run(player.getUUID(), slot, dungeon.getRandom().nextLong());
        run.beginFloor(Checkpoints.startFloor(data.checkpoint(player.getUUID())), area, run.seed);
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
        Refill.apply(player);
        long tEnd = System.nanoTime();
        EndlessGeneration.LOGGER.info("Started a run for {} in {} ms (rooms list {} ms, clearing {} old rooms {} ms, building {} rooms {} ms, teleport {} ms)",
                player.getGameProfile().getName(), (tEnd - t0) / 1_000_000, (tLib - t0) / 1_000_000, pending,
                (tClear - tLib) / 1_000_000, run.rooms.size(), (tBuild - tClear) / 1_000_000, (tEnd - tBuild) / 1_000_000);
        ctx.getSource().sendSuccess(() -> Component.translatable("endlessgeneration.start.ok"), false);
        showFloor(player, run);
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
        int deepest = run.deepest, floor = run.floor;
        endRun(data, run);
        sendHome(player, data);
        ctx.getSource().sendSuccess(() -> Component.translatable("endlessgeneration.giveup.ok", floor, deepest), false);
        return 1;
    }

    // ------------------------------------------------------------------ run lifecycle

    /** Ends a run: its rooms are queued to be cleared back to air. */
    private static void endRun(DungeonData data, Run run) {
        data.runs.remove(run.player);
        for (Run.PlacedRoom room : run.rooms) data.pendingClear.add(room.box);
        data.setDirty();
        EndlessGeneration.LOGGER.info("Run of {} ended on floor {} at depth {}", run.player, run.floor, run.deepest);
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
        if (run == null) return;
        if (Config.KEEP_INVENTORY.get()) {
            DEATHS.put(player.getUUID(), new DeathSnapshot(player.getInventory().save(new ListTag()),
                    player.experienceLevel, player.experienceProgress, player.totalExperience));
        }
        REFILL_ON_RESPAWN.add(player.getUUID());
        player.sendSystemMessage(Component.translatable("endlessgeneration.end.death", run.floor, run.deepest));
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

    private static final java.util.Set<java.util.UUID> REFILL_ON_RESPAWN = new java.util.HashSet<>();

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && REFILL_ON_RESPAWN.remove(p.getUUID())) Refill.apply(p);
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
            int deepest = run.deepest, floor = run.floor;
            player.getServer().execute(() -> player.sendSystemMessage(Component.translatable("endlessgeneration.resume", floor, deepest)));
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
            if (bossTick(dungeon, data, run, room, player)) continue; // went down to the next floor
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

    /**
     * The floor's boss room: spawns the boss when a player first walks in, opens the way down once every boss mob
     * is dead, and takes the player to the next floor when they stand on it. Returns true if the floor changed.
     */
    private static boolean bossTick(ServerLevel level, DungeonData data, Run run, Run.PlacedRoom here, ServerPlayer player) {
        Run.PlacedRoom room = null;
        for (Run.PlacedRoom r : run.rooms) if (r.boss) room = r;
        if (room == null) return false;
        if (room.bossState == 0 && room == here && (!Config.LOCK_BOSS_ROOM.get() || clearOfDoors(room, player))) {
            if (Config.LOCK_BOSS_ROOM.get()) {
                lockRoom(level, room);
                player.sendSystemMessage(Component.translatable("endlessgeneration.boss.locked"));
            }
            wakeBoss(level, run, room, player);
            data.setDirty();
        }
        if (room.bossState == 1 && room.bossMobs.stream().allMatch(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        })) {
            room.bossState = 2;
            BlockState exit = exitBlock();
            BlockPos centre = roomCentre(room);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) level.setBlock(centre.offset(dx, 0, dz), exit, Block.UPDATE_ALL);
            player.sendSystemMessage(Component.translatable("endlessgeneration.boss.dead",
                    exit.getBlock().getName().getString().toLowerCase(java.util.Locale.ROOT), run.floor + 1));
            data.setDirty();
        }
        if (room.bossState == 2 && room == here && player.onGround()) {
            BlockPos centre = roomCentre(room);
            if (Math.abs(player.getBlockX() - centre.getX()) <= 1 && Math.abs(player.getBlockZ() - centre.getZ()) <= 1
                    && player.getY() < centre.getY() + 1.5) {
                nextFloor(level, data, run, player);
                return true;
            }
        }
        return false;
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
                RoomMobs.scale(mob, run.floor);
                RoomMobs.tag(mob, run);
                mob.getPersistentData().putBoolean(EndlessGeneration.MOB_BOSS, true);
            }
            level.addFreshEntity(e);
            room.bossMobs.add(e.getUUID());
        }
        player.sendSystemMessage(Component.translatable("endlessgeneration.boss.awake", run.floor));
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
        player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot(), 0);
        Refill.apply(player);
        data.setDirty();
        EndlessGeneration.LOGGER.info("{} went down to floor {}", player.getGameProfile().getName(), run.floor);
        showFloor(player, run);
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
    }
}
