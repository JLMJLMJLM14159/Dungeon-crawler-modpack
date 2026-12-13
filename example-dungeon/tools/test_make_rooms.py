"""Tests for make_rooms.py: room lighting."""
import importlib.util
import os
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


if __name__ == '__main__':
    unittest.main()
