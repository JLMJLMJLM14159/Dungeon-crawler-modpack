package com.endlessgeneration;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** One player's current run: every room placed so far. Saved with the world. */
public final class Run {
    /** A door of a placed room, in world coordinates. cellX/cellZ is the chunk the door is in. */
    public record Door(int cellX, int cellZ, Direction facing, BlockPos pos) {
        public int nextCellX() { return cellX + facing.getStepX(); }
        public int nextCellZ() { return cellZ + facing.getStepZ(); }
    }

    public static final class PlacedRoom {
        public final String id;
        public final String type;
        public final int minCellX, minCellZ, cellsX, cellsZ;
        public final BoundingBox box;
        /** Fewest rooms you walk through from the start room to get here (0 = the start room). */
        public int depth;
        public final List<Door> doors;
        public boolean expanded;
        /** A player has been inside this room (shown on the map). */
        public boolean visited;
        /** This is the floor's boss room. */
        public boolean boss;
        /** Boss rooms: 0 = nobody has come in yet, 1 = fighting, 2 = boss dead and the way down is open. */
        public int bossState;
        /** Boss rooms: the mobs that have to die to open the way down. */
        public final List<UUID> bossMobs = new ArrayList<>();
        /**
         * Boss rooms: the smallest-x, smallest-z block of the 2x2 pad outside the walled-up way in, and where players appear inside when
         * it works. Null for boss rooms built before the pad (players walk in through the doorway instead).
         */
        public BlockPos bossPad, bossEntry;
        /** Challenge rooms (room_challenge* or loot_challenge*): where the start block and the reward marker are. Null for other rooms. */
        public BlockPos challengeStart, challengeMarker;
        public ChallengeRules.State challengeState = ChallengeRules.State.READY;
        /** Challenge rooms: the current wave's mobs. */
        public final List<UUID> challengeMobs = new ArrayList<>();

        PlacedRoom(String id, String type, int minCellX, int minCellZ, int cellsX, int cellsZ,
                   BoundingBox box, int depth, List<Door> doors, boolean expanded) {
            this.id = id;
            this.type = type;
            this.minCellX = minCellX;
            this.minCellZ = minCellZ;
            this.cellsX = cellsX;
            this.cellsZ = cellsZ;
            this.box = box;
            this.depth = depth;
            this.doors = doors;
            this.expanded = expanded;
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("id", id);
            t.putString("type", type);
            t.putIntArray("cells", new int[]{minCellX, minCellZ, cellsX, cellsZ});
            t.putIntArray("box", boxToArray(box));
            t.putInt("depth", depth);
            t.putBoolean("expanded", expanded);
            t.putBoolean("visited", visited);
            if (boss) {
                t.putBoolean("boss", true);
                t.putInt("bossState", bossState);
                ListTag mobs = new ListTag();
                for (UUID id : bossMobs) mobs.add(net.minecraft.nbt.NbtUtils.createUUID(id));
                t.put("bossMobs", mobs);
                if (bossPad != null) t.putLong("bossPad", bossPad.asLong());
                if (bossEntry != null) t.putLong("bossEntry", bossEntry.asLong());
            }
            if (challengeStart != null) {
                CompoundTag c = new CompoundTag();
                c.putLong("start", challengeStart.asLong());
                if (challengeMarker != null) c.putLong("marker", challengeMarker.asLong());
                c.putString("state", challengeState.kind().name());
                c.putInt("wave", challengeState.wave());
                ListTag mobs = new ListTag();
                for (UUID id : challengeMobs) mobs.add(net.minecraft.nbt.NbtUtils.createUUID(id));
                c.put("mobs", mobs);
                t.put("challenge", c);
            }
            ListTag d = new ListTag();
            for (Door door : doors) {
                CompoundTag dt = new CompoundTag();
                dt.putIntArray("cell", new int[]{door.cellX, door.cellZ});
                dt.putInt("facing", door.facing.get3DDataValue());
                dt.putLong("pos", door.pos.asLong());
                d.add(dt);
            }
            t.put("doors", d);
            return t;
        }

        static PlacedRoom load(CompoundTag t) {
            int[] c = t.getIntArray("cells");
            List<Door> doors = new ArrayList<>();
            for (Tag tag : t.getList("doors", Tag.TAG_COMPOUND)) {
                CompoundTag dt = (CompoundTag) tag;
                int[] cell = dt.getIntArray("cell");
                doors.add(new Door(cell[0], cell[1], Direction.from3DDataValue(dt.getInt("facing")), BlockPos.of(dt.getLong("pos"))));
            }
            PlacedRoom room = new PlacedRoom(t.getString("id"), t.getString("type"), c[0], c[1], c[2], c[3],
                    boxFromArray(t.getIntArray("box")), t.getInt("depth"), doors, t.getBoolean("expanded"));
            room.visited = t.getBoolean("visited");
            room.boss = t.getBoolean("boss");
            room.bossState = t.getInt("bossState");
            for (Tag id : t.getList("bossMobs", Tag.TAG_INT_ARRAY)) room.bossMobs.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
            if (t.contains("bossPad")) room.bossPad = BlockPos.of(t.getLong("bossPad"));
            if (t.contains("bossEntry")) room.bossEntry = BlockPos.of(t.getLong("bossEntry"));
            if (t.contains("challenge", Tag.TAG_COMPOUND)) {
                CompoundTag ch = t.getCompound("challenge");
                room.challengeStart = BlockPos.of(ch.getLong("start"));
                if (ch.contains("marker")) room.challengeMarker = BlockPos.of(ch.getLong("marker"));
                ChallengeRules.Kind kind = ChallengeRules.Kind.valueOf(ch.getString("state"));
                room.challengeState = kind == ChallengeRules.Kind.WAVE ? ChallengeRules.State.wave(ch.getInt("wave"))
                        : kind == ChallengeRules.Kind.DONE ? ChallengeRules.State.DONE : ChallengeRules.State.READY;
                for (Tag id : ch.getList("mobs", Tag.TAG_INT_ARRAY)) room.challengeMobs.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
            }
            return room;
        }
    }

    public final UUID player;
    public final int slot;
    /** Random seed of the current floor. */
    public long seed;
    /** Rooms of the current floor. */
    public final List<PlacedRoom> rooms = new ArrayList<>();
    public int roomsSinceRest;
    /** How long (ticks) half or more of the party has been on the current pad; saved so a restart doesn't reset it. */
    public int padWait;
    /** Deepest room depth the player has been in on this floor. */
    public int deepest;
    /** Current floor, starting at 1. */
    public int floor = 1;
    /** Floors take turns between two areas, so the next one can be built while the last one is cleared away. */
    public int area;
    /** Direction (from the floor's start room) the boss room is in. */
    public Direction bossDirection = Direction.NORTH;
    /** How many cells from the start room the boss room is. The other directions go half as far. */
    public int floorSize;
    private final Map<Long, PlacedRoom> byCell = new HashMap<>();
    /** Everyone in this run (a party shares one run), the player who started it first. */
    public final java.util.LinkedHashSet<UUID> members = new java.util.LinkedHashSet<>();
    /** Members who died and are watching until the others go down a floor, with the game mode to give back. */
    public final Map<UUID, String> spectating = new HashMap<>();
    /** The last floor each member was told about (DungeonRunEvent.FloorCleared), for members who were offline. */
    public final Map<UUID, Integer> seenFloor = new HashMap<>();
    /** Where players arrive on the current floor. */
    public net.minecraft.core.BlockPos spawn = net.minecraft.core.BlockPos.ZERO;

    public Run(UUID player, int slot, long seed) {
        this.player = player;
        this.slot = slot;
        this.seed = seed;
        members.add(player);
    }

    /** Counts as one player for difficulty, whatever its size (competitive mode). Saved with the run. */
    public boolean countAsOnePlayer;

    /** How many players the dungeon's difficulty is scaled for: every member, downed or dead ones too. */
    public int difficultyPlayers() {
        return countAsOnePlayer ? 1 : Math.max(1, members.size());
    }

    /** In the run and not dead (spectating). */
    public boolean isActive(UUID member) {
        return members.contains(member) && !spectating.containsKey(member);
    }

    /** Members still playing (not spectating). The run ends when there are none. */
    public List<UUID> activeMembers() {
        return members.stream().filter(m -> !spectating.containsKey(m)).toList();
    }

    /** Space between the two floor areas, in cells. */
    public static final int AREA_SPACING = 1024;

    public int startCellX() {
        return originCellX(slot);
    }

    public int startCellZ() {
        return area * AREA_SPACING;
    }

    /** Sets up floor {@code floor}: no rooms yet, a new seed, boss direction and size. */
    public void beginFloor(int floor, int area, long seed) {
        this.floor = floor;
        this.area = area;
        this.seed = seed;
        rooms.clear();
        byCell.clear();
        deepest = 0;
        roomsSinceRest = 0;
        padWait = 0;
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(seed);
        bossDirection = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        floorSize = Math.min(Config.FLOOR_SIZE_MAX.get(), Config.FLOOR_SIZE.get() + Config.FLOOR_SIZE_PER_FLOOR.get() * (floor - 1));
    }

    /** How far the cell is from the start room towards the boss (negative = away from it). */
    private int forward(int cellX, int cellZ) {
        return (cellX - startCellX()) * bossDirection.getStepX() + (cellZ - startCellZ()) * bossDirection.getStepZ();
    }

    /** How far the cell is from the start room sideways (relative to the boss direction). */
    private int sideways(int cellX, int cellZ) {
        Direction side = bossDirection.getClockWise();
        return Math.abs((cellX - startCellX()) * side.getStepX() + (cellZ - startCellZ()) * side.getStepZ());
    }

    private int halfSize() {
        return Math.max(1, floorSize / 2);
    }

    /** Ordinary rooms have to stay inside the floor: up to floorSize towards the boss, half that every other way. */
    public boolean inFloor(int cellX, int cellZ) {
        int f = forward(cellX, cellZ);
        return f >= -halfSize() && f < floorSize && sideways(cellX, cellZ) <= halfSize();
    }

    /** A door into this cell is where the boss room goes. */
    public boolean atBossEdge(int cellX, int cellZ) {
        return forward(cellX, cellZ) >= floorSize && sideways(cellX, cellZ) <= halfSize();
    }

    public boolean hasBossRoom() {
        for (PlacedRoom r : rooms) if (r.boss) return true;
        return false;
    }

    /** Each player gets their own far-away area of the dungeon dimension; every run of theirs reuses it. */
    public static int originCellX(int slot) {
        return slot * 4096;
    }

    public void add(PlacedRoom room) {
        rooms.add(room);
        for (int x = 0; x < room.cellsX; x++)
            for (int z = 0; z < room.cellsZ; z++)
                byCell.put(ChunkPos.asLong(room.minCellX + x, room.minCellZ + z), room);
    }

    /**
     * Sets every room's depth to its real distance from the start room, counting rooms walked
     * through open doors. Rooms can join up into loops, so a room first reached by a long way
     * round gets a smaller depth once a shorter way to it exists.
     */
    public void recomputeDepths() {
        if (rooms.isEmpty()) return;
        Map<PlacedRoom, Integer> dist = new HashMap<>();
        java.util.ArrayDeque<PlacedRoom> queue = new java.util.ArrayDeque<>();
        dist.put(rooms.get(0), 0);
        queue.add(rooms.get(0));
        while (!queue.isEmpty()) {
            PlacedRoom room = queue.poll();
            int d = dist.get(room);
            for (Door door : room.doors) {
                if (!isOpen(door)) continue;
                PlacedRoom next = roomAt(door.nextCellX(), door.nextCellZ());
                if (next != null && !dist.containsKey(next)) {
                    dist.put(next, d + 1);
                    queue.add(next);
                }
            }
        }
        for (PlacedRoom room : rooms) {
            Integer d = dist.get(room);
            if (d != null) room.depth = d;
        }
    }

    /** True if the door leads into a room that has a door facing back, i.e. you can walk through it. */
    public boolean isOpen(Door door) {
        PlacedRoom next = roomAt(door.nextCellX(), door.nextCellZ());
        if (next == null) return false;
        Direction back = door.facing.getOpposite();
        for (Door d : next.doors) {
            if (d.cellX == door.nextCellX() && d.cellZ == door.nextCellZ() && d.facing == back) return true;
        }
        return false;
    }

    public PlacedRoom roomAt(int cellX, int cellZ) {
        return byCell.get(ChunkPos.asLong(cellX, cellZ));
    }

    /** Number of rooms placed, not counting the start room. */
    public int roomCount() {
        return Math.max(0, rooms.size() - 1);
    }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("player", player);
        t.putInt("slot", slot);
        t.putLong("seed", seed);
        t.putInt("roomsSinceRest", roomsSinceRest);
        t.putInt("padWait", padWait);
        t.putInt("deepest", deepest);
        t.putInt("floor", floor);
        t.putInt("area", area);
        t.putInt("bossDirection", bossDirection.get3DDataValue());
        t.putInt("floorSize", floorSize);
        ListTag list = new ListTag();
        for (PlacedRoom r : rooms) list.add(r.save());
        t.put("rooms", list);
        ListTag ms = new ListTag();
        for (UUID m : members) ms.add(net.minecraft.nbt.NbtUtils.createUUID(m));
        t.put("members", ms);
        if (countAsOnePlayer) t.putBoolean("countAsOnePlayer", true);
        CompoundTag spec = new CompoundTag();
        spectating.forEach((id, mode) -> spec.putString(id.toString(), mode));
        t.put("spectating", spec);
        CompoundTag seen = new CompoundTag();
        seenFloor.forEach((id, f) -> seen.putInt(id.toString(), f));
        t.put("seenFloor", seen);
        t.putLong("spawn", spawn.asLong());
        return t;
    }

    static Run load(CompoundTag t) {
        Run run = new Run(t.getUUID("player"), t.getInt("slot"), t.getLong("seed"));
        if (t.contains("floor")) {
            run.floor = t.getInt("floor");
            run.area = t.getInt("area");
            run.bossDirection = Direction.from3DDataValue(t.getInt("bossDirection"));
            run.floorSize = t.getInt("floorSize");
        } else {
            // A run from before floors existed: it becomes floor 1, with its boss somewhere ahead.
            run.beginFloor(1, 0, run.seed);
        }
        run.roomsSinceRest = t.getInt("roomsSinceRest");
        run.padWait = t.getInt("padWait");
        for (Tag tag : t.getList("rooms", Tag.TAG_COMPOUND)) run.add(PlacedRoom.load((CompoundTag) tag));
        run.recomputeDepths();
        run.deepest = t.contains("deepest") ? t.getInt("deepest")
                : run.rooms.stream().filter(r -> r.visited).mapToInt(r -> r.depth).max().orElse(0);
        for (Tag id : t.getList("members", Tag.TAG_INT_ARRAY)) run.members.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
        CompoundTag spec = t.getCompound("spectating");
        for (String key : spec.getAllKeys()) run.spectating.put(UUID.fromString(key), spec.getString(key));
        CompoundTag seen = t.getCompound("seenFloor");
        for (String key : seen.getAllKeys()) run.seenFloor.put(UUID.fromString(key), seen.getInt(key));
        if (t.contains("spawn")) run.spawn = net.minecraft.core.BlockPos.of(t.getLong("spawn"));
        else if (!run.rooms.isEmpty()) {   // runs saved before 1.9.0: the middle of the start room, a bit up
            BoundingBox b = run.rooms.get(0).box;
            run.spawn = new net.minecraft.core.BlockPos((b.minX() + b.maxX()) / 2, b.minY() + 1, (b.minZ() + b.maxZ()) / 2);
        }
        if (run.members.isEmpty()) run.members.add(run.player);   // runs saved before parties
        run.countAsOnePlayer = t.getBoolean("countAsOnePlayer");
        return run;
    }

    static int[] boxToArray(BoundingBox b) {
        return new int[]{b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()};
    }

    static BoundingBox boxFromArray(int[] a) {
        return new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5]);
    }
}
