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
        public final int depth;
        public final List<Door> doors;
        public boolean expanded;
        /** A player has been inside this room (shown on the map). */
        public boolean visited;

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
            return room;
        }
    }

    public final UUID player;
    public final int slot;
    public final long seed;
    public final List<PlacedRoom> rooms = new ArrayList<>();
    public int roomsSinceRest;
    private final Map<Long, PlacedRoom> byCell = new HashMap<>();

    public Run(UUID player, int slot, long seed) {
        this.player = player;
        this.slot = slot;
        this.seed = seed;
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
        ListTag list = new ListTag();
        for (PlacedRoom r : rooms) list.add(r.save());
        t.put("rooms", list);
        return t;
    }

    static Run load(CompoundTag t) {
        Run run = new Run(t.getUUID("player"), t.getInt("slot"), t.getLong("seed"));
        run.roomsSinceRest = t.getInt("roomsSinceRest");
        for (Tag tag : t.getList("rooms", Tag.TAG_COMPOUND)) run.add(PlacedRoom.load((CompoundTag) tag));
        return run;
    }

    static int[] boxToArray(BoundingBox b) {
        return new int[]{b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()};
    }

    static BoundingBox boxFromArray(int[] a) {
        return new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5]);
    }
}
