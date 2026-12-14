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

    def test_lockboxes_make_only_the_challenge_chest_and_the_mine_ores_safe(self):
        # Deep Pockets 1.5.0: a container or a mined block touching a lockbox gives Safe items in a run.
        touching = lambda room, p: any((p[0] + dx, p[1] + dy, p[2] + dz) in room.blocks
                                       and room.blocks[(p[0] + dx, p[1] + dy, p[2] + dz)][0] == "deeppockets:lockbox"
                                       for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)))
        rooms = built()
        ch = rooms["loot_challenge"]
        self.assertTrue(touching(ch, find(ch, "minecraft:lodestone")[0]))   # the lodestone becomes the reward chest
        mine = rooms["room_mine"]
        for ore in find(mine, "minecraft:purple_wool"): self.assertTrue(touching(mine, ore), ore)
        for stone in find(mine, "minecraft:stone"): self.assertFalse(touching(mine, stone), stone)
        for name, room in rooms.items():
            for kind in ("minecraft:chest", "minecraft:barrel", "minecraft:trapped_chest"):
                for c in find(room, kind): self.assertFalse(touching(room, c), (name, c))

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


if __name__ == '__main__':
    unittest.main()
