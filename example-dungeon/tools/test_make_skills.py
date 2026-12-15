"""Tests for make_skills.py: the Dungeon Skills trees it writes."""
import importlib.util
import json
import os
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("make_skills", os.path.join(HERE, "make_skills.py"))
make_skills = importlib.util.module_from_spec(spec)
spec.loader.exec_module(make_skills)

TREES = ["permanent", "tank", "rogue", "bulwark", "shadow", "archer", "wizard"]
KNOWN_REWARDS = {"puffish_skills:attribute", "dungeonskills:xp_bonus",
                 "dungeonskills:run_start_points", "dungeonskills:weapon_attribute",
                 "dungeonskills:projectile_damage", "dungeonskills:give_item"}


class MakeSkillsTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.out = self.tmp.name
        make_skills.write(self.out)

    def tearDown(self):
        self.tmp.cleanup()

    def load(self, tree, name):
        with open(os.path.join(self.out, "categories", tree, name + ".json")) as f:
            return json.load(f)

    def test_seven_trees(self):
        with open(os.path.join(self.out, "config.json")) as f:
            config = json.load(f)
        self.assertEqual(config["categories"], TREES)
        for t in TREES:
            for name in ["category", "definitions", "skills", "connections"]:
                self.load(t, name)

    def test_counts(self):
        self.assertEqual(len(self.load("permanent", "skills")), 18)
        for t in TREES[1:]:
            n = len(self.load(t, "skills"))
            self.assertTrue(15 <= n <= 20, f"{t}: {n}")

    def test_permanent_exclusive(self):
        cat = self.load("permanent", "category")
        self.assertTrue(cat["exclusive_root"])
        self.assertEqual(cat["starting_points"], 2)
        pairs = {frozenset(p) for p in self.load("permanent", "connections")["exclusive"]["bidirectional"]}
        for trio in (["tank_bulwark", "tank_archer", "tank_wizard"], ["rogue_shadow", "rogue_archer", "rogue_wizard"]):
            for a in trio:
                for b in trio:
                    if a != b:
                        self.assertIn(frozenset((a, b)), pairs)
        roots = {k for k, v in self.load("permanent", "skills").items() if v.get("root")}
        self.assertEqual(roots, {"tank", "rogue"})

    def test_temp_trees_hidden(self):
        for t in TREES[1:]:
            self.assertFalse(self.load(t, "category")["unlocked_by_default"], t)
            exp = self.load(t, "experience")
            self.assertEqual(exp["sources"], [])

    def test_curves(self):
        expr = lambda t: self.load(t, "experience")["experience_per_level"]["data"]["expression"]
        self.assertEqual(expr("tank"), "150 + 125 * level ^ 2")
        self.assertEqual(expr("bulwark"), "50 + 28 * level ^ 2")
        self.assertEqual(expr("wizard"), "10 + 3 * level ^ 2")

    def test_level_limit_is_skill_count(self):
        for t in TREES[1:]:
            self.assertEqual(self.load(t, "experience")["level_limit"], len(self.load(t, "skills")), t)

    def test_perks_need_a_subclass(self):
        subs = {"tank_bulwark", "tank_archer", "tank_wizard", "rogue_shadow", "rogue_archer", "rogue_wizard"}
        pairs = self.load("permanent", "connections")["normal"]["bidirectional"]
        for a, b in pairs:
            self.assertFalse({a, b} & {"tank", "rogue"} and not {a, b} <= {"tank", "rogue"} | subs, (a, b))
        firsts = {b if a in subs else a for a, b in pairs if (a in subs) != (b in subs)} - {"tank", "rogue"}
        self.assertEqual(firsts, {"vitality_1", "quick_study_1", "head_start_1"})

    def test_archer_bow_skills_boost_arrows(self):
        defs = self.load("archer", "definitions")
        for d in ("steady_aim", "crossbowman"):
            self.assertEqual(defs[d]["rewards"][0]["type"], "dungeonskills:projectile_damage")

    def gifts(self, pick):
        return [r["data"] for r in self.load("permanent", "definitions")[pick]["rewards"]
                if r["type"] == "dungeonskills:give_item"]

    def test_classes_give_an_iron_weapon_in_slot_1(self):
        for pick, item, blade in (("rogue", "miapi:modular_dagger", "blade_dagger"),
                                  ("tank", "miapi:modular_longsword", "blade_longsword")):
            (g,) = self.gifts(pick)
            self.assertEqual((g["item"], g["slot"], g["fallback"]), (item, "hotbar.0", "minecraft:iron_sword"))
            text = json.dumps(g["miapi_modules"])
            self.assertIn('"module": "%s"' % blade, text)
            self.assertIn('material', text)
            self.assertIn('iron', text)

    def test_subclasses_give_their_item(self):
        want = {"tank_bulwark": ("minecraft:shield", "offhand"),
                "tank_archer": ("minecraft:bow", "hotbar.1"), "rogue_archer": ("minecraft:bow", "hotbar.1"),
                "rogue_shadow": ("manacharms:ring", "curios:ring"),
                "tank_wizard": ("manacharms:ring", "curios:ring"),
                "rogue_wizard": ("manacharms:ring", "curios:ring")}
        for pick, (item, slot) in want.items():
            self.assertEqual((self.gifts(pick)[0]["item"], self.gifts(pick)[0]["slot"]), (item, slot), pick)

    def test_starter_rings_are_iron_band_modular_rings(self):
        for pick, stone in (("rogue_shadow", "feather"), ("tank_wizard", "gunpowder"), ("rogue_wizard", "gunpowder")):
            (g,) = self.gifts(pick)
            tree = g["miapi_modules"]
            self.assertEqual((tree["module"], json.loads(tree["moduleData"]["properties"])),
                             ("manacharms_ring_band", {"material": "iron"}), pick)
            sub = tree["subModules"]["0"]
            self.assertEqual((sub["module"], json.loads(sub["moduleData"]["properties"])),
                             ("manacharms_ring_stone", {"material": stone}), pick)

    def test_reward_ids_known(self):
        for t in TREES:
            for d in self.load(t, "definitions").values():
                for r in d["rewards"]:
                    self.assertIn(r["type"], KNOWN_REWARDS)

    def test_connections_name_real_skills(self):
        for t in TREES:
            skills = self.load(t, "skills")
            conns = self.load(t, "connections")
            for group in conns.values():
                for pair in group["bidirectional"]:
                    for s in pair:
                        self.assertIn(s, skills, f"{t}: {s}")
            for s in skills.values():
                self.assertIn(s["definition"], self.load(t, "definitions"))


if __name__ == "__main__":
    unittest.main()
