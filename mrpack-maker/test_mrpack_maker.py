import json
import unittest
import urllib.error

from mrpack_maker import (NoModsFolder, auto_skipped, build_index, exclude, find_root, lookup, tree_lines)


class FindRoot(unittest.TestCase):
    def test_find_root_flat(self):
        self.assertEqual(find_root(["mods/a.jar", "config/x.toml"]), "")

    def test_find_root_nested(self):
        self.assertEqual(find_root(["MyPack/mods/a.jar", "MyPack/config/x.toml"]), "MyPack/")

    def test_no_mods_folder(self):
        with self.assertRaises(NoModsFolder):
            find_root(["config/x.toml", "readme.txt"])


class Skipping(unittest.TestCase):
    def test_auto_skip(self):
        self.assertTrue(auto_skipped("logs/latest.log"))
        self.assertTrue(auto_skipped("crash-reports/c.txt"))
        self.assertTrue(auto_skipped("usercache.json"))
        self.assertFalse(auto_skipped("config/x.toml"))


class Tree(unittest.TestCase):
    def test_tree_collapses(self):
        rels = [f"config/f{i:02}.toml" for i in range(25)]
        lines = tree_lines(rels, set())
        self.assertEqual(sum(1 for l in lines if l.strip().startswith("config/f")), 20)
        self.assertTrue(any("5 more" in l for l in lines))
        lines = tree_lines(rels, {"config"})
        self.assertEqual(sum(1 for l in lines if l.strip().startswith("config/f")), 25)


class Exclude(unittest.TestCase):
    def test_exclude_folder(self):
        left, n = exclude(["config/jei/a", "config/jeiz", "mods/x.jar"], "config/jei")
        self.assertEqual(left, ["config/jeiz", "mods/x.jar"])
        self.assertEqual(n, 1)

    def test_exclude_normalises(self):
        left, n = exclude(["config/jei/a", "mods/x.jar"], "Config\\JEI\\")
        self.assertEqual(left, ["mods/x.jar"])
        self.assertEqual(n, 1)

    def test_exclude_unknown(self):
        left, n = exclude(["mods/x.jar"], "nope")
        self.assertEqual((left, n), (["mods/x.jar"], 0))


def version(files):
    return {"id": "v", "files": files}


class Lookup(unittest.TestCase):
    def test_lookup_picks_matching_file(self):
        other = {"url": "https://cdn.modrinth.com/other.jar", "hashes": {"sha1": "ff", "sha512": "o512"}, "size": 1,
                 "primary": True}
        match = {"url": "https://cdn.modrinth.com/a.jar", "hashes": {"sha1": "aa", "sha512": "a512"}, "size": 5,
                 "primary": False}

        def post(url, body):
            return {"aa": version([other, match])}

        found = lookup(["aa"], post=post)
        self.assertEqual(found["aa"]["url"], "https://cdn.modrinth.com/a.jar")
        self.assertEqual(found["aa"]["sha512"], "a512")

    def test_offline_all_overrides(self):
        def post(url, body):
            raise urllib.error.URLError("down")

        found = lookup(["aa"], post=post)
        self.assertEqual(found, {})
        index, overrides = build_index("P", "1.0.0", [("mods/a.jar", b"x"), ("config/c", b"y")], found)
        self.assertEqual(index["files"], [])
        self.assertEqual(sorted(r for r, _ in overrides), ["config/c", "mods/a.jar"])


class Index(unittest.TestCase):
    def test_index_shape(self):
        import hashlib
        data = b"jarbytes"
        sha1 = hashlib.sha1(data).hexdigest()
        found = {sha1: {"url": "https://cdn.modrinth.com/a.jar", "sha1": sha1, "sha512": "s512", "size": len(data)}}
        index, overrides = build_index("P", "2.0.0", [("mods/a.jar", data)], found)
        self.assertEqual(index["formatVersion"], 1)
        self.assertEqual(index["game"], "minecraft")
        self.assertEqual(index["versionId"], "2.0.0")
        self.assertEqual(index["name"], "P")
        self.assertEqual(index["dependencies"], {"minecraft": "1.20.1", "forge": "47.4.29"})
        self.assertEqual(index["files"], [{
            "path": "mods/a.jar",
            "hashes": {"sha1": sha1, "sha512": "s512"},
            "downloads": ["https://cdn.modrinth.com/a.jar"],
            "fileSize": len(data),
            "env": {"client": "required", "server": "required"},
        }])
        self.assertEqual(overrides, [])
        json.dumps(index)


if __name__ == "__main__":
    unittest.main()
