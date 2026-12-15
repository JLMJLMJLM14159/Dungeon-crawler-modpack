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


# Effect id -> the old one-per-effect item it replaced (Mana Charms 2.0.0 rings/charms are modular).
EFFECTS = {c.split(":")[1].removesuffix("_ring").removesuffix("_charm"): c for c in CHARMS}


def effect_key(entry):
    """An entry's item name, except a modular ring/charm counts as the old item of its set_charm effect."""
    name = entry.get("name")
    if name in ("manacharms:ring", "manacharms:charm"):
        for f in entry.get("functions", []):
            if f.get("function") == "manacharms:set_charm" and isinstance(f.get("effects"), list) \
                    and len(f["effects"]) == 1:
                return EFFECTS.get(f["effects"][0], name)
    return name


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
    return {effect_key(e) for p in table["pools"] for e in p["entries"]}


def chance(table, item):
    """Chance at luck 0 that the pool holding `item` gives it (single-roll pools)."""
    for p in table["pools"]:
        w = {e.get("name", "empty"): e.get("weight", 1) for e in p["entries"]}
        if item in w:
            return w[item] / sum(w.values())
    return 0


USELESS_ENCHANTS = {"minecraft:" + e for e in ("lure", "luck_of_the_sea", "impaling", "riptide", "loyalty", "channeling",
                                               "respiration", "aqua_affinity", "depth_strider", "frost_walker",
                                               "binding_curse", "vanishing_curse")}


def item_entries(node):
    """Every item entry anywhere in a loot table."""
    out = []
    if isinstance(node, dict):
        if node.get("type") == "minecraft:item":
            out.append(node)
        for v in node.values():
            out += item_entries(v)
    elif isinstance(node, list):
        for v in node:
            out += item_entries(v)
    return out


def all_tables():
    return glob.glob(os.path.join(DATA, "*", "loot_tables", "**", "*.json"), recursive=True)


class LootTest(unittest.TestCase):
    def test_no_candles_or_ink_sacs(self):
        for path in all_tables():
            names = all_names(load(path))
            self.assertNotIn("minecraft:ink_sac", names, path)
            self.assertFalse(any(n.endswith("candle") for n in names), path)

    def test_books_never_get_useless_enchantments(self):
        for path in all_tables():
            for e in item_entries(load(path)):
                if e["name"] not in ("minecraft:book", "minecraft:enchanted_book"):
                    continue
                for f in e.get("functions", []):
                    fn = f["function"]
                    # enchant_with_levels can't be limited, so books mustn't use it
                    self.assertNotEqual("minecraft:enchant_with_levels", fn, path)
                    if fn == "minecraft:enchant_randomly":
                        self.assertIn("enchantments", f, path)
                        self.assertFalse(set(f["enchantments"]) & USELESS_ENCHANTS, path)
                    if fn == "minecraft:set_enchantments":
                        self.assertFalse(set(f["enchantments"]) & USELESS_ENCHANTS, path)

    def test_high_level_books_are_one_max_level_useful_enchantment(self):
        t = load(os.path.join(DATA, "exampledungeon", "loot_tables", "books", "high_level.json"))
        entries = t["pools"][0]["entries"]
        got = {}
        for e in entries:
            self.assertEqual("minecraft:book", e["name"])
            [f] = e["functions"]
            self.assertEqual("minecraft:set_enchantments", f["function"])
            got.update(f["enchantments"])
        self.assertEqual(25, len(got))
        self.assertEqual(5, got["minecraft:sharpness"])
        self.assertEqual(1, got["minecraft:mending"])
        self.assertFalse(set(got) & USELESS_ENCHANTS)

    def test_boss_vault_and_challenge_still_give_high_level_books(self):
        for name in ("boss", "vault", "challenge", "treasury"):
            refs = [e for p in chest(name)["pools"] for e in p["entries"]
                    if e.get("type") == "minecraft:loot_table" and e.get("name") == "exampledungeon:books/high_level"]
            self.assertTrue(refs, name)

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
            pool = next(q for q in chest(t)["pools"] if any(effect_key(e) in CHARMS for e in q["entries"]))
            w = [e.get("weight", 1) for e in pool["entries"]]
            c = sum(e.get("weight", 1) for e in pool["entries"] if effect_key(e) in CHARMS)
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
        tables = [chest(t) for t in ("supplies", "library", "armory", "vault", "boss", "challenge", "nether", "treasury")]
        tables.append(load(os.path.join(ENTITIES, "vindicator.json")))
        for t in tables:
            pool = next(p for p in t["pools"] if any(effect_key(e) in CHARMS for e in p["entries"]))
            got = {effect_key(e): (e.get("weight"), e.get("quality")) for e in pool["entries"] if effect_key(e) in CHARMS}
            self.assertEqual(set(got), CHARMS)
            self.assertEqual(len(set(got.values())), 1, got)

    def test_no_table_names_an_old_ring_or_charm(self):
        for path in all_tables():
            self.assertFalse(CHARMS & all_names(load(path)), path)

    def test_every_modular_ring_and_charm_gets_set_charm(self):
        seen = 0
        for path in all_tables():
            for e in item_entries(load(path)):
                if e["name"] in ("manacharms:ring", "manacharms:charm"):
                    seen += 1
                    fns = [f["function"] for f in e.get("functions", [])]
                    self.assertIn("manacharms:set_charm", fns, path)
        self.assertGreater(seen, 0)

    def test_amethyst_and_glass_in_library_and_supplies(self):
        for t in ("library", "supplies"):
            n = names(chest(t))
            self.assertIn("minecraft:amethyst_shard", n, t)
            self.assertIn("minecraft:glass", n, t)

    def test_upgrade_templates_in_the_vault(self):
        self.assertIn("minecraft:netherite_upgrade_smithing_template", names(chest("vault")))

    def test_deeper_floors_bring_better_loot(self):
        # "quality" makes an entry more common with luck, which Endless Generation raises on each floor.
        for t in ("vault", "armory", "ores", "boss", "treasury"):
            q = [e.get("quality", 0) for p in chest(t)["pools"] for e in p["entries"]]
            self.assertTrue(any(x > 0 for x in q), t)

    def test_treasury_bands_favour_rare_metals(self):
        t = chest("treasury")
        found = 0
        for e in item_entries(t):
            for f in e.get("functions", []):
                if f.get("function") == "manacharms:set_charm":
                    found += 1
                    b = f["bands"]
                    self.assertGreater(b.get("gold", 0) + b.get("diamond", 0) + b.get("netherite", 0),
                                       b.get("copper", 0) + b.get("iron", 0))
                    self.assertGreaterEqual(b.get("netherite", 0), 5)
        self.assertGreater(found, 0)


if __name__ == "__main__":
    unittest.main()
