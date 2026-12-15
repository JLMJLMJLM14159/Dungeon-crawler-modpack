package com.endlessgeneration;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 * The rules for which room is picked are in {@link RoomRules#weight}: change them there.
 */
public final class Planner {
    /** Applied to every room: data/endlessgeneration/worldgen/processor_list/rooms.json. */
    static final ResourceLocation SHARED_PROCESSORS = new ResourceLocation(EndlessGeneration.MOD_ID, "rooms");
    /** Y level of every room's bottom layer (its floor). */
    public static final int BASE_Y = 64;

    private Planner() {}

    // ------------------------------------------------------------------ rules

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
            int w = RoomRules.weight(t.type(), t.minFloor(), t.maxFloor(), depth, run.floor, run.roomsSinceRest, deadEndAllowed, t.doors().size() == 1);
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
        // Only rooms allowed on this floor (f<N> and to<N> in the name); see RoomRules.minFloor and maxFloor.
        List<RoomLibrary.RoomTemplate> forFloor = library.stream().filter(t -> RoomRules.allowedOn(t.minFloor(), t.maxFloor(), run.floor)).toList();
        List<RoomLibrary.RoomTemplate> candidates = forFloor.stream().filter(t -> t.type().equals("boss")).toList();
        if (candidates.isEmpty()) candidates = forFloor.stream().filter(t -> t.type().equals("room")).toList();
        if (candidates.isEmpty()) candidates = forFloor.stream().filter(t -> !t.type().equals("start") && !t.type().equals("exit")).toList();
        List<RoomLibrary.RoomTemplate> exits = forFloor.stream().filter(t -> t.type().equals("exit")).toList();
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
        // Prefer a boss room with space behind it for an exit room.
        java.util.Map<Placement, List<ExitPlan>> plans = new java.util.HashMap<>();
        for (Placement o : options) plans.put(o, exitPlans(run, o, door, exits));
        List<Placement> withExit = options.stream().filter(o -> !plans.get(o).isEmpty()).toList();
        if (!withExit.isEmpty()) options = withExit;
        Placement p = options.get(random.nextInt(options.size()));
        Run.PlacedRoom room = place(level, run, p.template, p, depth, random);
        room.boss = true;
        // The exit room is built now, behind a walled-up doorway that only opens once the boss is dead.
        List<ExitPlan> mine = plans.get(p);
        if (!mine.isEmpty()) {
            Direction best = mine.get(0).facing();
            List<ExitPlan> same = mine.stream().filter(e -> e.facing() == best).toList();
            ExitPlan plan = same.get(random.nextInt(same.size()));
            Run.PlacedRoom exit = place(level, run, plan.exit().template, plan.exit(), depth + 1, random);
            exit.expanded = true;
            seal(level, room.doors.get(plan.bossDoor()));
        }
        // The way in is walled up for good. A pad in front of it, in the room before, lets the party in.
        if (Config.LOCK_BOSS_ROOM.get()) placePad(level, room, door);
        // Mobs saved in the boss room count as bosses too (the configured boss is added when a player walks in).
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(room.box.minX(), room.box.minY(), room.box.minZ(),
                room.box.maxX() + 1, room.box.maxY() + 1, room.box.maxZ() + 1);
        for (net.minecraft.world.entity.Mob mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area,
                net.minecraft.world.entity.Entity::isAlive)) {
            room.bossMobs.add(mob.getUUID());
            RoomMobs.makeBoss(mob, run.floor);
        }
        run.recomputeDepths();
        EndlessGeneration.LOGGER.debug("Boss room {} placed at cell {},{} on floor {}", p.template.id(), p.minCellX, p.minCellZ, run.floor);
        return true;
    }

    /**
     * Walls up the boss room's way in (behind {@code door}, a door of the room before it) and lays a 2x2 pad on that
     * room's floor in front of it, centred on the doorway (see {@link BossPad}). Standing on the pad is the only way into the boss room.
     */
    private static void placePad(ServerLevel level, Run.PlacedRoom room, Run.Door door) {
        for (Run.Door d : room.doors) {
            if (d.nextCellX() != door.cellX() || d.nextCellZ() != door.cellZ() || d.facing() != door.facing().getOpposite()) continue;
            seal(level, d);
            room.bossEntry = d.pos().relative(door.facing(), 4).above();
            break;
        }
        BlockPos d = door.pos();
        int[] corner = BossPad.corner(d.getX(), d.getZ(), door.facing().getStepX(), door.facing().getStepZ());
        room.bossPad = new BlockPos(corner[0], d.getY(), corner[1]);
        layPad(level, room.bossPad);
    }

    /**
     * Lays the 2x2 boss pad whose smallest-x, smallest-z block is {@code corner}, and clears the two blocks above it
     * (slabs, carpet, a raised walkway...) so the pad is what you stand on, not something you can't reach.
     */
    public static void layPad(ServerLevel level, BlockPos corner) {
        BlockState pad = padBlock();
        for (int dx = 0; dx <= 1; dx++)
            for (int dz = 0; dz <= 1; dz++) {
                BlockPos at = corner.offset(dx, 0, dz);
                level.setBlock(at, pad, Block.UPDATE_CLIENTS);
                for (int up = 1; up <= 2; up++)
                    if (!level.getBlockState(at.above(up)).isAir()) level.setBlock(at.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
    }

    /** The block the boss room's pad is made of (config bossPadBlock). */
    static BlockState padBlock() {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(Config.BOSS_PAD_BLOCK.get());
        Block block = id == null ? Blocks.AIR : net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id);
        return (block == Blocks.AIR ? Blocks.GILDED_BLACKSTONE : block).defaultBlockState();
    }

    /** An exit room that fits behind one of a boss room's doors, before either is placed. */
    record ExitPlan(int bossDoor, Direction facing, Placement exit) {}

    /**
     * Every way an exit_ room fits behind a boss room placed at {@code boss} (entered through {@code entrance}):
     * not through the entrance, not over the boss room, and across from the entrance first (then the sides).
     */
    private static List<ExitPlan> exitPlans(Run run, Placement boss, Run.Door entrance, List<RoomLibrary.RoomTemplate> exits) {
        List<ExitPlan> out = new ArrayList<>();
        if (exits.isEmpty()) return out;
        List<Run.Door> doors = doorsOf(boss);
        List<Direction> facings = doors.stream().map(Run.Door::facing).distinct().toList();
        for (Direction facing : RoomRules.exitDoorOrder(facings, entrance.facing().getOpposite())) {
            for (int i = 0; i < doors.size(); i++) {
                Run.Door d = doors.get(i);
                if (d.facing() != facing || (d.nextCellX() == entrance.cellX() && d.nextCellZ() == entrance.cellZ())) continue;
                for (RoomLibrary.RoomTemplate t : exits)
                    for (Rotation rotation : Rotation.values())
                        for (RoomLibrary.LocalDoor local : t.doors()) {
                            if (rotation.rotate(local.facing()) != facing.getOpposite()) continue;
                            Placement e = placementAnchoredAt(t, rotation, d.nextCellX(), d.nextCellZ(), local);
                            if (fits(run, e) && !overlaps(e, boss)) out.add(new ExitPlan(i, facing, e));
                        }
            }
        }
        return out;
    }

    /** Where a placement's doors will be, worked out the same way {@link #place} does. */
    private static List<Run.Door> doorsOf(Placement p) {
        List<Run.Door> doors = new ArrayList<>();
        for (RoomLibrary.LocalDoor local : p.template.doors()) {
            BlockPos pos = StructureTemplate.calculateRelativePosition(p.settings, local.pos()).offset(p.origin);
            doors.add(new Run.Door(Math.floorDiv(pos.getX(), RoomLibrary.CELL), Math.floorDiv(pos.getZ(), RoomLibrary.CELL),
                    p.settings.getRotation().rotate(local.facing()), pos));
        }
        return doors;
    }

    private static boolean overlaps(Placement a, Placement b) {
        return a.minCellX < b.minCellX + b.cellsX && b.minCellX < a.minCellX + a.cellsX
                && a.minCellZ < b.minCellZ + b.cellsZ && b.minCellZ < a.minCellZ + a.cellsZ;
    }

    /**
     * Once the boss is dead: opens the doorway into the floor's exit room. Floors started before exit rooms were
     * built with the boss room have none yet, so one is built now instead. Returns the exit room, or null if there
     * isn't one (the way down then goes in the boss room).
     */
    public static Run.PlacedRoom openExit(ServerLevel level, Run run, Run.PlacedRoom boss, List<RoomLibrary.RoomTemplate> library) {
        for (Run.PlacedRoom r : run.rooms) {
            if (!r.type.equals("exit")) continue;
            for (Run.Door d : boss.doors)
                if (run.roomAt(d.nextCellX(), d.nextCellZ()) == r) {
                    open(level, d, r);
                    return r;
                }
        }
        return placeExit(level, run, boss, library);
    }

    /**
     * Builds an exit_ room behind one of the boss room's other doors (across from the entrance
     * if it fits) and opens that doorway. Returns the exit room, or null if there's no exit_ room or nowhere it fits.
     */
    private static Run.PlacedRoom placeExit(ServerLevel level, Run run, Run.PlacedRoom boss, List<RoomLibrary.RoomTemplate> library) {
        List<RoomLibrary.RoomTemplate> exits = library.stream()
                .filter(t -> t.type().equals("exit") && RoomRules.allowedOn(t.minFloor(), t.maxFloor(), run.floor)).toList();
        if (exits.isEmpty()) return null;
        RandomSource random = RandomSource.create(run.seed ^ 0x5EED_E417L);
        Run.Door entrance = null;
        for (Run.Door d : boss.doors) {
            Run.PlacedRoom n = run.roomAt(d.nextCellX(), d.nextCellZ());
            if (n != null && n != boss) entrance = d;
        }
        List<Direction> facings = boss.doors.stream().map(Run.Door::facing).distinct().toList();
        List<Direction> order = entrance == null ? facings : RoomRules.exitDoorOrder(facings, entrance.facing());
        for (Direction facing : order) {
            for (Run.Door door : boss.doors) {
                if (door.facing() != facing || door == entrance) continue;
                List<Placement> options = new ArrayList<>();
                for (RoomLibrary.RoomTemplate t : exits)
                    for (Rotation rotation : Rotation.values())
                        for (RoomLibrary.LocalDoor local : t.doors()) {
                            if (rotation.rotate(local.facing()) != facing.getOpposite()) continue;
                            Placement p = placementAnchoredAt(t, rotation, door.nextCellX(), door.nextCellZ(), local);
                            if (fits(run, p)) options.add(p);
                        }
                if (options.isEmpty()) continue;
                Placement p = options.get(random.nextInt(options.size()));
                Run.PlacedRoom exit = place(level, run, p.template, p, boss.depth + 1, random);
                exit.expanded = true;
                open(level, door, exit);
                return exit;
            }
        }
        return null;
    }

    /**
     * Opens a walled-up doorway of a room into the room just built behind it: the wall goes wherever the new room's
     * own doorway is open, so the two openings match.
     */
    private static void open(ServerLevel level, Run.Door door, Run.PlacedRoom behind) {
        for (Run.Door other : behind.doors) {
            if (other.facing() != door.facing().getOpposite()) continue;
            // The other room's doorway into this cell. (Its marker can sit a block to the side of this one's when the
            // room is rotated; the openings themselves still line up.)
            if (other.nextCellX() != Math.floorDiv(door.pos().getX(), RoomLibrary.CELL)
                    || other.nextCellZ() != Math.floorDiv(door.pos().getZ(), RoomLibrary.CELL)) continue;
            Direction side = other.facing().getClockWise();
            BlockPos base = other.pos().above();
            for (int up = 0; up < 8; up++) {
                BlockPos row = base.above(up);
                if (!level.getBlockState(row).isAir()) break;
                for (Direction s : new Direction[]{side, side.getOpposite()}) {
                    for (int i = (s == side ? 0 : 1); i <= 8; i++) {
                        BlockPos pos = row.relative(s, i);
                        if (!level.getBlockState(pos).isAir()) break;
                        level.setBlock(pos.relative(other.facing()), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
            level.playSound(null, door.pos().above(), net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.6f);
            return;
        }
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
        // Empty the room's space first: anything left there (a run that was never cleared away, say) would otherwise
        // show through wherever the room itself is open.
        clearBlocks(level, new BoundingBox(p.minCellX * RoomLibrary.CELL, BASE_Y, p.minCellZ * RoomLibrary.CELL,
                (p.minCellX + p.cellsX) * RoomLibrary.CELL - 1, BASE_Y + t.size().getY() - 1, (p.minCellZ + p.cellsZ) * RoomLibrary.CELL - 1));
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
        if (ChallengeRoom.isChallenge(t.id())) ChallengeRoom.setUp(level, room);
        EndlessGeneration.LOGGER.debug("Placed {} at cell {},{} (depth {})", t.id(), p.minCellX, p.minCellZ, depth);
        return room;
    }

    /**
     * Fills a doorway that leads nowhere (or the boss room's doorway, once the fight starts). The opening is the air above the door marker, in the wall's plane;
     * it's filled with the wall block found next to the opening.
     */
    /** Turns every block in {@code box} into air (containers are emptied first so they don't spill). */
    static void clearBlocks(ServerLevel level, BoundingBox box) {
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++)
                level.getChunk(cx, cz); // loads the chunk if needed
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (level.getBlockState(pos).isAir()) continue;
            net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof net.minecraft.world.Container c) c.clearContent();
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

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
