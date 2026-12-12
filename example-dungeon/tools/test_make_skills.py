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
                 "dungeonskills:run_start_points", "dungeonskills:weapon_attribute"}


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
        self.assertEqual(self.load("tank", "experience")["experience_per_level"]["data"]["expression"], "500 + 100 * level ^ 2")
        self.assertEqual(self.load("archer", "experience")["experience_per_level"]["data"]["expression"], "150 + 23 * level ^ 2")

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
