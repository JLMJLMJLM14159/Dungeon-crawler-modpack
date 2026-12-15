"""Checks on the example dungeon's loot tables (kubejs/data/*/loot_tables)."""
import glob
import json
import os
import unittest

DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "kubejs", "data")
CHESTS = os.path.join(DATA, "exampledungeon", "loot_tables", "chests")
ENTITIES = os.path.join(DATA, "minecraft", "loot_tables", "entities")
CHARMS = {"manacharms:" + c for c in ("dash_ring", "shockwave_ring", "seeker_ring", "bloodthirst_ring",
                                      "mending_ring", "mana_crystal", "flowing_charm", "glass_charm",
                                      "strength_charm", "vitality_charm", "guardian_charm", "marksman_charm",
                                      "berserker_charm", "ember_ring", "frost_ring", "vampire_ring", "thorns_ring",
                                      "last_stand_ring", "bolt_ring")}


def load(path):
    with open(path) as f:
        return json.load(f)


MOBS = ("zombie", "husk", "drowned", "zombie_villager", "spider", "cave_spider", "wither_skeleton", "skeleton",
        "stray", "creeper", "blaze", "magma_cube", "zombified_piglin", "evoker", "vindicator")


def all_names(node):
    """Every item name anywhere in a loot table, including nested and alternative entries."""
    out = set()
    if isinstance(node, dict):
        if isinstance(node.get("name"), str):
            out.add(node["name"])
        for v in node.values():
            out |= all_names(v)
    elif isinstance(node, list):
        for v in node:
            out |= all_names(v)
    return out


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
    def test_no_table_names_the_removed_leap_ring(self):
        for path in glob.glob(os.path.join(DATA, "*", "loot_tables", "**", "*.json"), recursive=True):
            self.assertNotIn("manacharms:leap_ring", all_names(load(path)), path)

    def test_torch_recipes_are_left_alone(self):
        for name in ("torch", "soul_torch"):
            self.assertFalse(os.path.exists(os.path.join(DATA, "minecraft", "recipes", name + ".json")), name)

    def test_no_torches(self):
        for path in glob.glob(os.path.join(CHESTS, "*.json")):
            self.assertNotIn("minecraft:torch", names(load(path)), path)

    def test_crying_obsidian_more_common(self):
        self.assertAlmostEqual(chance(chest("vault"), "minecraft:crying_obsidian"), 0.25)
        self.assertAlmostEqual(chance(chest("ores"), "minecraft:crying_obsidian"), 0.08)
        self.assertAlmostEqual(chance(chest("armory"), "minecraft:crying_obsidian"), 0.06)

    def test_charm_chances(self):
        want = {"supplies": 0.12, "library": 0.15, "armory": 0.30, "challenge": 0.40, "nether": 0.30}
        for t, p in want.items():
            pool = next(q for q in chest(t)["pools"] if any(e.get("name") in CHARMS for e in q["entries"]))
            w = [e.get("weight", 1) for e in pool["entries"]]
            c = sum(e.get("weight", 1) for e in pool["entries"] if e.get("name") in CHARMS)
            self.assertAlmostEqual(c / sum(w), p, delta=0.02, msg=t)

    def test_junk_removed(self):
        junk = {"minecraft:rotten_flesh", "minecraft:spider_eye", "minecraft:carrot", "minecraft:potato",
                "minecraft:wither_skeleton_skull"}
        for path in glob.glob(os.path.join(ENTITIES, "*.json")):
            self.assertFalse(junk & all_names(load(path)), path)
        for mob in MOBS:
            self.assertTrue(os.path.exists(os.path.join(ENTITIES, mob + ".json")), mob)

    def test_bonus_pool_present(self):
        for mob in MOBS:
            t = load(os.path.join(ENTITIES, mob + ".json"))
            ok = False
            for p in t["pools"]:
                conds = json.dumps(p.get("conditions", []))
                if "killed_by_player" in conds and "endlessgeneration_spawner" in conds and "random_chance" in conds:
                    ok = True
            self.assertTrue(ok, mob)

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

    def test_every_charm_is_as_likely_as_the_others(self):
        tables = [chest(t) for t in ("supplies", "library", "armory", "vault", "boss", "challenge", "nether")]
        tables.append(load(os.path.join(ENTITIES, "vindicator.json")))
        for t in tables:
            pool = next(p for p in t["pools"] if any(e.get("name") in CHARMS for e in p["entries"]))
            got = {e["name"]: (e.get("weight"), e.get("quality")) for e in pool["entries"] if e.get("name") in CHARMS}
            self.assertEqual(set(got), CHARMS)
            self.assertEqual(len(set(got.values())), 1, got)

    def test_upgrade_templates_in_the_vault(self):
        self.assertIn("minecraft:netherite_upgrade_smithing_template", names(chest("vault")))

    def test_deeper_floors_bring_better_loot(self):
        # "quality" makes an entry more common with luck, which Endless Generation raises on each floor.
        for t in ("vault", "armory", "ores", "boss"):
            q = [e.get("quality", 0) for p in chest(t)["pools"] for e in p["entries"]]
            self.assertTrue(any(x > 0 for x in q), t)


if __name__ == "__main__":
    unittest.main()
