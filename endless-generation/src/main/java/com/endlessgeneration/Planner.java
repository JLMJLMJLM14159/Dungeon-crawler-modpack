package com.endlessgeneration;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides which room goes behind each door, and places it.
 * The rules are all in {@link #weight}: change them there.
 */
public final class Planner {
    /** Applied to every room: data/endlessgeneration/worldgen/processor_list/rooms.json. */
    static final ResourceLocation SHARED_PROCESSORS = new ResourceLocation(EndlessGeneration.MOD_ID, "rooms");
    /** Y level of every room's bottom layer (its floor). */
    public static final int BASE_Y = 64;

    private Planner() {}

    // ------------------------------------------------------------------ rules

    /**
     * How likely a room type is to be picked for the next room. 0 = never.
     * depth = how many rooms away from the start this room is.
     */
    static int weight(String type, int depth, Run run, boolean deadEndAllowed, boolean isDeadEnd) {
        if (isDeadEnd && !deadEndAllowed) return 0;
        return switch (type) {
            case "start" -> 0;                                         // only ever used for the first room
            case "corridor" -> 50;
            case "room" -> 30;
            case "loot" -> depth >= 3 ? 8 : 0;                         // no loot right next to the start
            case "rest" -> run.roomsSinceRest >= 12 ? 40 : 0;          // a rest room roughly every 12+ rooms
            case "boss" -> 0;                                          // placed separately, at the floor's edge (placeBoss)
            default -> 10;
        };
    }

    // ------------------------------------------------------------------ run start

    /** Places the start room of a new run. Returns the position to put the player at, or null. */
    public static BlockPos startRun(ServerLevel level, Run run, List<RoomLibrary.RoomTemplate> library) {
        RandomSource random = RandomSource.create(run.seed);
        List<RoomLibrary.RoomTemplate> starts = library.stream().filter(r -> r.type().equals("start")).toList();
        if (starts.isEmpty()) {
            EndlessGeneration.LOGGER.warn("No start_ rooms found; using any room as the start");
            starts = library;
        }
        RoomLibrary.RoomTemplate start = starts.get(random.nextInt(starts.size()));
        Placement p = placementAnchoredAt(start, Rotation.NONE, run.startCellX(), run.startCellZ(), null);
        Run.PlacedRoom room = place(level, run, start, p, 0, random);
        // Stand in the middle of the start room, on the floor.
        return new BlockPos((room.box.minX() + room.box.maxX()) / 2, room.box.minY() + 1, (room.box.minZ() + room.box.maxZ()) / 2);
    }

    // ------------------------------------------------------------------ expanding

    /** Called when the player is in {@code room}: make sure every door of it leads somewhere (or is sealed). */
    public static void expand(ServerLevel level, Run run, Run.PlacedRoom room, List<RoomLibrary.RoomTemplate> library) {
        if (room.expanded) return;
        room.expanded = true;
        RandomSource random = RandomSource.create(run.seed ^ ((long) room.minCellX * 341873128712L + (long) room.minCellZ * 132897987541L));
        for (int i = 0; i < room.doors.size(); i++) {
            Run.Door door = room.doors.get(i);
            int nx = door.nextCellX(), nz = door.nextCellZ();
            Run.PlacedRoom neighbour = run.roomAt(nx, nz);
            if (neighbour != null) {
                boolean connects = neighbour.doors.stream().anyMatch(d ->
                        d.cellX() == nx && d.cellZ() == nz && d.facing() == door.facing().getOpposite());
                if (!connects) seal(level, door);
                continue;
            }
            // Other doors that still lead somewhere new: this room's remaining ones, and those of rooms not built round yet.
            int othersOpen = liveDoorCount(run);
            for (int j = i + 1; j < room.doors.size(); j++) if (isLive(run, room.doors.get(j))) othersOpen++;
            if (!placeBehind(level, run, room, door, library, random, othersOpen)) seal(level, door);
        }
    }

    private static boolean placeBehind(ServerLevel level, Run run, Run.PlacedRoom from, Run.Door door,
                                       List<RoomLibrary.RoomTemplate> library, RandomSource random, int othersOpen) {
        int depth = from.depth + 1;
        Direction entryFacing = door.facing().getOpposite();
        int targetX = door.nextCellX(), targetZ = door.nextCellZ();
        boolean needBoss = !run.hasBossRoom();
        if (!run.inFloor(targetX, targetZ)) {
            // Past the floor's edge only the boss room goes, on the boss's side
            // (or anywhere, if this is the very last way on and there's still no boss room).
            if (needBoss && (run.atBossEdge(targetX, targetZ) || othersOpen == 0))
                return placeBoss(level, run, door, library, random, depth);
            return false;
        }
        // Only allow a dead end (1-door room) if the floor still has other unexplored doors, so it never closes itself off.
        boolean deadEndAllowed = othersOpen >= 2;

        // Every (room, rotation, door) combination that fits, with its weight.
        List<Placement> options = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        for (RoomLibrary.RoomTemplate t : library) {
            int w = weight(t.type(), depth, run, deadEndAllowed, t.doors().size() == 1);
            if (w <= 0) continue;
            for (Rotation rotation : Rotation.values()) {
                for (RoomLibrary.LocalDoor local : t.doors()) {
                    if (rotation.rotate(local.facing()) != entryFacing) continue;
                    Placement p = placementAnchoredAt(t, rotation, targetX, targetZ, local);
                    if (fits(run, p) && insideFloor(run, p)) {
                        options.add(p);
                        weights.add(w);
                    }
                }
            }
        }
        if (options.isEmpty()) return needBoss && othersOpen == 0 && placeBoss(level, run, door, library, random, depth);
        int total = weights.stream().mapToInt(Integer::intValue).sum();
        int pick = random.nextInt(total);
        for (int i = 0; i < options.size(); i++) {
            pick -= weights.get(i);
            if (pick < 0) {
                Placement p = options.get(i);
                place(level, run, p.template, p, depth, random);
                run.recomputeDepths();
                run.roomsSinceRest = p.template.type().equals("rest") ? 0 : run.roomsSinceRest + 1;
                return true;
            }
        }
        return false;
    }

    /**
     * Places the floor's boss room behind {@code door}: a boss_ room if there is one, otherwise an ordinary room_
     * (the boss is spawned in it all the same). It may stick out past the floor's edge.
     */
    private static boolean placeBoss(ServerLevel level, Run run, Run.Door door, List<RoomLibrary.RoomTemplate> library,
                                     RandomSource random, int depth) {
        List<RoomLibrary.RoomTemplate> candidates = library.stream().filter(t -> t.type().equals("boss")).toList();
        if (candidates.isEmpty()) candidates = library.stream().filter(t -> t.type().equals("room")).toList();
        if (candidates.isEmpty()) candidates = library.stream().filter(t -> !t.type().equals("start")).toList();
        Direction entryFacing = door.facing().getOpposite();
        List<Placement> options = new ArrayList<>();
        for (RoomLibrary.RoomTemplate t : candidates)
            for (Rotation rotation : Rotation.values())
                for (RoomLibrary.LocalDoor local : t.doors()) {
                    if (rotation.rotate(local.facing()) != entryFacing) continue;
                    Placement p = placementAnchoredAt(t, rotation, door.nextCellX(), door.nextCellZ(), local);
                    if (fits(run, p)) options.add(p);
                }
        if (options.isEmpty()) return false;
        Placement p = options.get(random.nextInt(options.size()));
        Run.PlacedRoom room = place(level, run, p.template, p, depth, random);
        room.boss = true;
        // Mobs saved in the boss room count as bosses too (the configured boss is added when a player walks in).
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(room.box.minX(), room.box.minY(), room.box.minZ(),
                room.box.maxX() + 1, room.box.maxY() + 1, room.box.maxZ() + 1);
        for (net.minecraft.world.entity.Mob mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area,
                net.minecraft.world.entity.Entity::isAlive)) {
            room.bossMobs.add(mob.getUUID());
            mob.getPersistentData().putBoolean(EndlessGeneration.MOB_BOSS, true);
        }
        run.recomputeDepths();
        EndlessGeneration.LOGGER.debug("Boss room {} placed at cell {},{} on floor {}", p.template.id(), p.minCellX, p.minCellZ, run.floor);
        return true;
    }

    /** True if the door leads to an empty cell where a room may still go. */
    private static boolean isLive(Run run, Run.Door d) {
        int x = d.nextCellX(), z = d.nextCellZ();
        if (run.roomAt(x, z) != null) return false;
        return run.inFloor(x, z) || (run.atBossEdge(x, z) && !run.hasBossRoom());
    }

    /** Doors of rooms not built round yet that still lead somewhere new. */
    private static int liveDoorCount(Run run) {
        int open = 0;
        for (Run.PlacedRoom r : run.rooms) {
            if (r.expanded) continue;
            for (Run.Door d : r.doors) if (isLive(run, d)) open++;
        }
        return open;
    }

    private static boolean insideFloor(Run run, Placement p) {
        for (int x = 0; x < p.cellsX; x++)
            for (int z = 0; z < p.cellsZ; z++)
                if (!run.inFloor(p.minCellX + x, p.minCellZ + z)) return false;
        return true;
    }

    // ------------------------------------------------------------------ geometry

    /** Where a template ends up for a given rotation, aligned to the chunk grid. */
    record Placement(RoomLibrary.RoomTemplate template, StructurePlaceSettings settings, BlockPos origin,
                     int minCellX, int minCellZ, int cellsX, int cellsZ) {}

    /**
     * Places the template so that {@code anchorDoor} (or, if null, the template's corner) lands in cell (cellX, cellZ).
     */
    static Placement placementAnchoredAt(RoomLibrary.RoomTemplate t, Rotation rotation, int cellX, int cellZ,
                                         RoomLibrary.LocalDoor anchorDoor) {
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation);
        BoundingBox box0 = t.template().getBoundingBox(settings, BlockPos.ZERO);
        int cellsX = (box0.getXSpan() + RoomLibrary.CELL - 1) / RoomLibrary.CELL;
        int cellsZ = (box0.getZSpan() + RoomLibrary.CELL - 1) / RoomLibrary.CELL;
        int relCellX = 0, relCellZ = 0;
        if (anchorDoor != null) {
            BlockPos p = StructureTemplate.calculateRelativePosition(settings, anchorDoor.pos());
            relCellX = Math.floorDiv(p.getX() - box0.minX(), RoomLibrary.CELL);
            relCellZ = Math.floorDiv(p.getZ() - box0.minZ(), RoomLibrary.CELL);
        }
        int minCellX = cellX - relCellX, minCellZ = cellZ - relCellZ;
        BlockPos origin = new BlockPos(minCellX * RoomLibrary.CELL - box0.minX(), BASE_Y - box0.minY(), minCellZ * RoomLibrary.CELL - box0.minZ());
        return new Placement(t, settings, origin, minCellX, minCellZ, cellsX, cellsZ);
    }

    private static boolean fits(Run run, Placement p) {
        for (int x = 0; x < p.cellsX; x++)
            for (int z = 0; z < p.cellsZ; z++)
                if (run.roomAt(p.minCellX + x, p.minCellZ + z) != null) return false;
        return true;
    }

    private static Run.PlacedRoom place(ServerLevel level, Run run, RoomLibrary.RoomTemplate t, Placement p, int depth, RandomSource random) {
        // Random block swaps: the room's own processor list (same id as the room) first, then the shared one.
        Registry<StructureProcessorList> lists = level.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST);
        lists.getOptional(t.id()).ifPresent(l -> l.list().forEach(p.settings::addProcessor));
        lists.getOptional(SHARED_PROCESSORS).ifPresent(l -> l.list().forEach(p.settings::addProcessor));
        p.settings.setRandom(random);
        // Blocks that can't stay where they ended up (e.g. floating redstone dust after a random swap) pop off while
        // the room is placed. They should just vanish, so remove any items that appear in the room while it's built.
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(
                p.minCellX * RoomLibrary.CELL - 1, BASE_Y - 1, p.minCellZ * RoomLibrary.CELL - 1,
                (p.minCellX + p.cellsX) * RoomLibrary.CELL + 1, BASE_Y + t.size().getY() + 1, (p.minCellZ + p.cellsZ) * RoomLibrary.CELL + 1);
        java.util.Set<net.minecraft.world.entity.Entity> itemsBefore =
                new java.util.HashSet<>(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area));
        java.util.Set<net.minecraft.world.entity.Entity> mobsBefore =
                new java.util.HashSet<>(level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area));
        t.template().placeInWorld(level, p.origin, p.origin, p.settings, random, Block.UPDATE_CLIENTS);
        for (net.minecraft.world.entity.item.ItemEntity item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area))
            if (!itemsBefore.contains(item)) item.discard();
        // Mobs saved in the room: apply their settings (chance to be there, random equipment).
        for (net.minecraft.world.entity.Mob mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area))
            if (!mobsBefore.contains(mob)) RoomMobs.setUp(level, mob, depth, run, random);
        List<Run.Door> doors = new ArrayList<>();
        for (RoomLibrary.LocalDoor local : t.doors()) {
            BlockPos pos = StructureTemplate.calculateRelativePosition(p.settings, local.pos()).offset(p.origin);
            // The jigsaw block becomes whatever its "Turns into" field says (normally the floor block).
            level.setBlock(pos, local.finalState(), Block.UPDATE_CLIENTS);
            doors.add(new Run.Door(Math.floorDiv(pos.getX(), RoomLibrary.CELL), Math.floorDiv(pos.getZ(), RoomLibrary.CELL),
                    p.settings.getRotation().rotate(local.facing()), pos));
        }
        BoundingBox box = new BoundingBox(p.minCellX * RoomLibrary.CELL, BASE_Y, p.minCellZ * RoomLibrary.CELL,
                (p.minCellX + p.cellsX) * RoomLibrary.CELL - 1, BASE_Y + t.size().getY() - 1, (p.minCellZ + p.cellsZ) * RoomLibrary.CELL - 1);
        Run.PlacedRoom room = new Run.PlacedRoom(t.id().toString(), t.type(), p.minCellX, p.minCellZ, p.cellsX, p.cellsZ,
                box, depth, doors, false);
        run.add(room);
        EndlessGeneration.LOGGER.debug("Placed {} at cell {},{} (depth {})", t.id(), p.minCellX, p.minCellZ, depth);
        return room;
    }

    /**
     * Fills a doorway that leads nowhere (or the boss room's doorway, once the fight starts). The opening is the air above the door marker, in the wall's plane;
     * it's filled with the wall block found next to the opening.
     */
    static void seal(ServerLevel level, Run.Door door) {
        Direction side = door.facing().getClockWise();
        BlockPos base = door.pos().above();
        BlockState wall = null;
        for (int i = 1; i <= 8 && wall == null; i++) {
            for (Direction s : new Direction[]{side, side.getOpposite()}) {
                BlockState st = level.getBlockState(base.relative(s, i));
                if (!st.isAir()) {
                    wall = st;
                    break;
                }
            }
        }
        if (wall == null) return;
        for (int up = 0; up < 8; up++) {
            BlockPos row = base.above(up);
            if (!level.getBlockState(row).isAir()) break;
            for (Direction s : new Direction[]{side, side.getOpposite()}) {
                for (int i = (s == side ? 0 : 1); i <= 8; i++) {
                    BlockPos pos = row.relative(s, i);
                    if (!level.getBlockState(pos).isAir()) break;
                    level.setBlock(pos, wall, Block.UPDATE_CLIENTS);
                }
            }
        }
    }
}
