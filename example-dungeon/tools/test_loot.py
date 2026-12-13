"""Checks on the example dungeon's loot tables (kubejs/data/*/loot_tables)."""
import glob
import json
import os
import unittest

DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "kubejs", "data")
CHESTS = os.path.join(DATA, "exampledungeon", "loot_tables", "chests")
ENTITIES = os.path.join(DATA, "minecraft", "loot_tables", "entities")
CHARMS = {"manacharms:" + c for c in ("dash_ring", "leap_ring", "shockwave_ring", "seeker_ring", "bloodthirst_ring",
                                      "mending_ring", "mana_crystal", "flowing_charm", "glass_charm")}


def load(path):
    with open(path) as f:
        return json.load(f)


def chest(name):
    return load(os.path.join(CHESTS, name + ".json"))


def names(table):
    return {e.get("name") for p in table["pools"] for e in p["entries"]}


def chance(table, item):
    """Chance at luck 0 that the pool holding `item` gives it (single-roll pools)."""
    for p in table["pools"]:
        w = {e.get("name", "empty"): e.get("weight", 1) for e in p["entries"]}
        if item in w:
            return w[item] / sum(w.values())
    return 0


class LootTest(unittest.TestCase):
    def test_torch_recipes_are_switched_off(self):
        for name in ("torch", "soul_torch"):
            path = os.path.join(DATA, "minecraft", "recipes", name + ".json")
            self.assertTrue(os.path.exists(path), path)
            self.assertEqual(load(path)["conditions"], [{"type": "forge:false"}])

    def test_no_torches(self):
        for path in glob.glob(os.path.join(CHESTS, "*.json")):
            self.assertNotIn("minecraft:torch", names(load(path)), path)

    def test_crying_obsidian_more_common(self):
        self.assertAlmostEqual(chance(chest("vault"), "minecraft:crying_obsidian"), 0.25)
        self.assertAlmostEqual(chance(chest("ores"), "minecraft:crying_obsidian"), 0.08)
        self.assertAlmostEqual(chance(chest("armory"), "minecraft:crying_obsidian"), 0.06)

    def test_zombies_husks_skeletons_drop_vanilla_loot(self):
        for mob in ("zombie", "husk", "skeleton"):
            self.assertFalse(os.path.exists(os.path.join(ENTITIES, mob + ".json")), mob)

    def test_vindicators_keep_rare_drops_and_charms_but_no_trims(self):
        v = names(load(os.path.join(ENTITIES, "vindicator.json")))
        self.assertIn("minecraft:emerald", v)
        self.assertIn("minecraft:book", v)
        self.assertTrue(CHARMS <= v)
        self.assertFalse(any(n and n.endswith("_armor_trim_smithing_template") for n in v))

    def test_boss_chest(self):
        b = names(chest("boss"))
        self.assertTrue(CHARMS <= b)
        self.assertIn("minecraft:netherite_upgrade_smithing_template", b)

    def test_upgrade_templates_in_the_vault(self):
        self.assertIn("minecraft:netherite_upgrade_smithing_template", names(chest("vault")))

    def test_deeper_floors_bring_better_loot(self):
        # "quality" makes an entry more common with luck, which Endless Generation raises on each floor.
        for t in ("vault", "armory", "ores", "boss"):
            q = [e.get("quality", 0) for p in chest(t)["pools"] for e in p["entries"]]
            self.assertTrue(any(x > 0 for x in q), t)


if __name__ == "__main__":
    unittest.main()
