"""Tests for make_rooms.py: room lighting and the rooms it builds."""
import importlib.util
import json
import os
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("make_rooms", os.path.join(HERE, "make_rooms.py"))
make_rooms = importlib.util.module_from_spec(spec)
spec.loader.exec_module(make_rooms)


class LightsTest(unittest.TestCase):
    def test_every_floor_cell_has_a_light_within_four_blocks(self):
        # Light 15 at the ceiling, 5 blocks above the feet: within 4 sideways leaves light >= 6 everywhere.
        for sx, sz in ((16, 16), (32, 32), (16, 32), (12, 20)):
            room = make_rooms.Room(sx, sz)
            room.lights()
            lights = [(x, z) for (x, y, z), (name, _, _) in room.blocks.items()
                      if y == room.h - 1 and name == 'minecraft:glowstone']
            for x in range(1, sx - 1):
                for z in range(1, sz - 1):
                    near = min(abs(x - lx) + abs(z - lz) for lx, lz in lights)
                    self.assertLessEqual(near, 4, f"{sx}x{sz} room: ({x}, {z}) is {near} from a light")


def built():
    """Runs make_rooms into a temporary folder and returns its rooms by name."""
    if not hasattr(built, "rooms"):
        make_rooms.OUT = tempfile.mkdtemp()
        make_rooms.main()
        built.rooms = make_rooms.BUILT
    return built.rooms


def find(room, name):
    return [pos for pos, (n, _, _) in room.blocks.items() if n == name]


def mobs(room, kind):
    return [e for e in room.entities if e["nbt"]["id"] == "minecraft:" + kind]


class RoomsTest(unittest.TestCase):
    def test_boss_arena_is_bright(self):
        boss = built()["boss_arena"]
        lights = [(x, z) for (x, y, z), (n, props, _) in boss.blocks.items()
                  if n == "minecraft:light" and props.get("level") == "15" and y == 3]
        for x in range(1, boss.sx - 1):
            for z in range(1, boss.sz - 1):
                self.assertLessEqual(min(abs(x - a) + abs(z - b) for a, b in lights), 4, (x, z))

    def test_rest_room_has_a_strongbox(self):
        self.assertEqual(len(find(built()["rest_campfire"], "deeppockets:strongbox")), 1)

    def test_mine_is_quick(self):
        mine = built()["room_mine"]
        ores = find(mine, "minecraft:purple_wool")
        stone = find(mine, "minecraft:stone")
        self.assertTrue(18 <= len(ores) <= 24, len(ores))
        self.assertGreaterEqual(len(ores) / (len(ores) + len(stone)), 0.18)   # at least about 1 in 5 of the mineable blocks
        for (x, y, z) in ores:   # every ore touches the tunnel's air (sideways or from below)
            around = [(x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1), (x, y - 1, z)]
            open_ = lambda p: p not in mine.blocks or mine.blocks[p][0] == "minecraft:lantern"
            self.assertTrue(any(open_(p) for p in around), (x, y, z))

    def test_mine_has_no_rail(self):
        self.assertEqual(find(built()["room_mine"], "minecraft:rail"), [])

    def test_mine_is_a_narrow_low_tunnel(self):
        mine = built()["room_mine"]
        air = [(x, y, z) for x in range(2, 14) for y in range(1, mine.h - 1) for z in range(1, 15)
               if (x, y, z) not in mine.blocks]
        outside = [p for p in air if not (p[2] in (7, 8) and p[1] <= 3)]
        self.assertLessEqual(len(outside), 2, outside)   # only the chest nook is outside the 2-wide, 3-high tunnel
        for x in range(2, 14):                            # and the tunnel goes all the way through
            self.assertNotIn((x, 1, 7), mine.blocks)

    def test_every_chest_can_open(self):
        # a chest won't open with a solid block on top of it
        see_through = ("minecraft:cobweb", "minecraft:lantern", "minecraft:torch", "minecraft:glass")
        for name, room in built().items():
            for (x, y, z) in find(room, "minecraft:chest") + find(room, "minecraft:trapped_chest"):
                above = room.blocks.get((x, y + 1, z))
                self.assertTrue(above is None or above[0] in see_through, (name, (x, y, z), above))

    def test_mine_ore_weights(self):
        here = os.path.join(HERE, "..", "kubejs", "data", "endlessgeneration", "worldgen", "processor_list", "rooms")
        with open(os.path.join(here, "room_mine.json")) as f:
            out = json.load(f)["processors"][0]["rules"][0]["outputs"]
        self.assertNotIn("minecraft:stone", out)
        self.assertEqual(out.get("minecraft:iron_ore"), 30)
        # every output must be breakable with Locked Blocks (ores are; crying obsidian isn't)
        self.assertTrue(all(k.endswith("_ore") for k in out), out)
        self.assertNotIn("room_f3_mine", built())
        self.assertFalse(os.path.exists(os.path.join(here, "room_f3_mine.json")))

    def test_no_lockboxes(self):
        # Deep Pockets 1.7.0: every block mined in a run drops Safe items, so lockboxes do nothing any more.
        for name, room in built().items():
            self.assertEqual(find(room, "deeppockets:lockbox"), [], name)

    def test_exit_room_has_crafting_stations(self):
        # After the boss fight: somewhere to smelt, craft and fix gear before going down.
        r = built()["exit_portal"]
        stations = ("minecraft:crafting_table", "minecraft:furnace", "minecraft:blast_furnace", "minecraft:smoker",
                    "miapi:modular_work_bench", "minecraft:anvil", "minecraft:smithing_table", "minecraft:grindstone")
        for name in stations:
            spots = find(r, name)
            self.assertEqual(len(spots), 1, name)
            x, y, z = spots[0]
            self.assertEqual(y, 1, name)
            self.assertIn(x, (1, 14), name)               # against a side wall, clear of the gilded ring (5-10)
            self.assertTrue(1 <= z <= 6, name)            # away from the doorway on the south wall
        self.assertEqual(len(find(r, "minecraft:chest")), 1)

    def test_challenge_room(self):
        r = built()["loot_challenge"]
        self.assertEqual(len(find(r, "minecraft:polished_blackstone_pressure_plate")), 1)
        self.assertEqual(len(find(r, "minecraft:lodestone")), 1)
        self.assertEqual(r.entities, [])

    def test_nether_room(self):
        r = built()["loot_f3_nether"]
        self.assertEqual((r.sx, r.sz), (32, 32))
        spawners = [nbt for n, _, nbt in r.blocks.values() if n == "minecraft:spawner"]
        self.assertEqual(len(spawners), 1)
        self.assertEqual(spawners[0]["SpawnData"]["entity"]["id"], "minecraft:blaze")
        self.assertIn(len(mobs(r, "wither_skeleton")), (2, 3))
        self.assertEqual(len(mobs(r, "magma_cube")), 2)
        self.assertEqual(len(mobs(r, "zombified_piglin")), 1)
        chests = [nbt["LootTable"] for n, _, nbt in r.blocks.values() if nbt and "LootTable" in nbt]
        self.assertEqual(chests, ["exampledungeon:chests/nether"])

    def test_spawner_is_breakable(self):
        with open(os.path.join(HERE, "..", "kubejs", "data", "lockedblocks", "tags", "blocks", "breakable.json")) as f:
            self.assertIn("minecraft:spawner", json.load(f)["values"])


NEW_ROOMS = ["room_to8_storeroom", "corridor_collapsed", "room_shrine", "room_kitchen", "corridor_arrow_trap",
             "room_f5_mushroom_cave", "room_f5_ice_crypt", "room_f6_lava_bridge",
             "room_f7_bastion", "room_f7_archive", "room_f10_end_ruin", "loot_f10_treasury"]

# Blocks a player walks through (feet or head).
PASSABLE = {None, "minecraft:water", "minecraft:cobweb", "minecraft:lantern", "minecraft:soul_lantern", "minecraft:light",
            "minecraft:powder_snow", "minecraft:snow", "minecraft:vine", "minecraft:glow_lichen", "minecraft:sculk_vein",
            "minecraft:tripwire", "minecraft:tripwire_hook", "minecraft:fern", "minecraft:grass", "minecraft:dead_bush",
            "minecraft:chain", "minecraft:redstone_wire", "minecraft:crimson_roots", "minecraft:warped_roots",
            "minecraft:nether_sprouts", "minecraft:twisting_vines", "minecraft:weeping_vines", "minecraft:hanging_roots",
            "minecraft:end_rod", "minecraft:sea_pickle", "minecraft:lever"}
PASSABLE_ENDINGS = ("carpet", "pressure_plate", "torch", "candle", "button", "_mushroom", "_sapling", "banner", "_sign")
HURTS_TOO_MUCH = ("minecraft:lava", "minecraft:fire", "minecraft:soul_fire")


def block(room, x, y, z):
    b = room.blocks.get((x, y, z))
    return b[0] if b else None


def passable(room, x, y, z):
    n = block(room, x, y, z)
    return n in PASSABLE or (n is not None and n.endswith(PASSABLE_ENDINGS))


def is_bottom_slab(room, x, y, z):
    b = room.blocks.get((x, y, z))
    return b is not None and b[0].endswith("_slab") and b[1].get("type") == "bottom"


def stands(room, x, z):
    """Heights (in half blocks) a player can stand at in column (x, z)."""
    out = []
    for y in range(1, room.h - 1):
        n = block(room, x, y, z)
        if n in HURTS_TOO_MUCH:
            continue
        if passable(room, x, y, z):
            below = block(room, x, y - 1, z)
            if below is None or below in HURTS_TOO_MUCH or (below != "minecraft:water" and passable(room, x, y - 1, z)):
                continue
            if passable(room, x, y + 1, z):
                out.append(2 * y)
        elif is_bottom_slab(room, x, y, z):
            if passable(room, x, y + 1, z) and (y + 2 >= room.h - 1 or passable(room, x, y + 2, z)):
                out.append(2 * y + 1)
    return out


def doorways(room):
    """The doorway cell (x, z) of each jigsaw: the gap in the wall above it."""
    return [(x, z) for (x, y, z), (n, _, _) in room.blocks.items() if n == "minecraft:jigsaw"]


def reachable(room, start):
    seen = {(start[0], start[1], h) for h in stands(room, *start)}
    todo = list(seen)
    while todo:
        x, z, h = todo.pop()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            if not (0 <= nx < room.sx and 0 <= nz < room.sz):
                continue
            for nh in stands(room, nx, nz):
                if abs(nh - h) <= 2 and (nx, nz, nh) not in seen:
                    seen.add((nx, nz, nh)); todo.append((nx, nz, nh))
    return {(x, z) for x, z, _ in seen}


class NewRoomsTest(unittest.TestCase):
    def test_new_rooms_have_their_floor_tags(self):
        rooms = built()
        for name in NEW_ROOMS + ["room_to8_crypt"]:
            self.assertIn(name, rooms)
        self.assertNotIn("room_crypt", rooms)

    def test_new_rooms_connect_their_doorways(self):
        for name, room in built().items():
            if name == "boss_arena":
                continue   # its doorways are bricked up until the boss dies, by design
            doors = doorways(room)
            if len(doors) < 2:
                continue
            got = reachable(room, doors[0])
            for d in doors[1:]:
                self.assertIn(d, got, f"{name}: can't walk from doorway {doors[0]} to {d}")

    def test_no_walkway_beside_lava_above_your_feet(self):
        # A lava source fills its block up to about 0.9; stand next to it lower than that and you burn.
        for name, room in built().items():
            for x in range(room.sx):
                for z in range(room.sz):
                    for h in stands(room, x, z):
                        feet = h / 2
                        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                            for y in range(room.h):
                                if block(room, x + dx, y, z + dz) == "minecraft:lava":
                                    self.assertFalse(y < feet + 1.8 and y + 0.9 > feet,
                                                     f"{name}: standing at ({x}, {feet}, {z}) touches lava at y={y}")

    def test_piglins_never_meet_their_enemies(self):
        # Piglins and brutes attack wither skeletons and hunt hoglins: they'd fight before the player gets there.
        for name, room in built().items():
            if mobs(room, "piglin") or mobs(room, "piglin_brute"):
                for enemy in ("wither_skeleton", "hoglin", "wither"):
                    self.assertEqual(mobs(room, enemy), [], f"{name}: {enemy}")

    def test_piglins_never_zombify(self):
        for name, room in built().items():
            for kind in ("piglin", "piglin_brute", "hoglin"):
                for e in mobs(room, kind):
                    self.assertEqual(e["nbt"].get("IsImmuneToZombification"), 1, name)

    def test_late_rooms_have_their_own_mobs(self):
        r = built()
        self.assertGreaterEqual(len(mobs(r["room_f7_bastion"], "piglin_brute")), 1)
        self.assertGreaterEqual(len(mobs(r["room_f10_end_ruin"], "enderman")), 1)
        self.assertGreaterEqual(len(mobs(r["room_f10_end_ruin"], "shulker")), 1)
        self.assertGreaterEqual(len(mobs(r["room_f5_ice_crypt"], "stray")), 2)
        self.assertGreaterEqual(len(find(r["room_f5_ice_crypt"], "minecraft:powder_snow")), 3)
        self.assertGreater(len(find(r["room_f6_lava_bridge"], "minecraft:lava")), 0)

    def test_treasury_room(self):
        r = built()["loot_f10_treasury"]
        self.assertEqual(len(doorways(r)), 1)
        tables = {nbt["LootTable"] for n, _, nbt in r.blocks.values() if nbt and "LootTable" in nbt
                  and n == "minecraft:chest"}
        self.assertEqual(tables, {"exampledungeon:chests/treasury"})

    def test_every_new_room_is_lit(self):
        lights = ("minecraft:glowstone", "minecraft:sea_lantern", "minecraft:shroomlight", "minecraft:ochre_froglight",
                  "minecraft:verdant_froglight", "minecraft:pearlescent_froglight", "minecraft:light",
                  "minecraft:lantern")   # corridors are lit by a lantern, like the old ones
        for name in NEW_ROOMS:
            room = built()[name]
            self.assertTrue(any(n in lights for n, _, _ in room.blocks.values()), name)


if __name__ == '__main__':
    unittest.main()
