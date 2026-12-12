import os
import pathlib
import tempfile
import unittest
import zipfile

import update_custom_mods as u


def make_zip(path, files):
    with zipfile.ZipFile(path, "w") as z:
        for name, data in files.items():
            z.writestr(name, data)


def read(path):
    with open(path) as f:
        return f.read()


class UnzipTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.dir = self.tmp.name
        self.dest = os.path.join(self.dir, "instance")
        os.makedirs(self.dest)
        self.zip = os.path.join(self.dir, "a.zip")

    def tearDown(self):
        self.tmp.cleanup()

    def test_unzip_writes_and_lists(self):
        make_zip(self.zip, {"kubejs/": "", "kubejs/data/b.json": "b", "kubejs/data/a.json": "a"})
        written = u.unzip_into(self.zip, self.dest, [], backup=False)
        self.assertEqual(written, ["kubejs/data/a.json", "kubejs/data/b.json"])
        self.assertEqual(read(os.path.join(self.dest, "kubejs/data/a.json")), "a")

    def test_unzip_deletes_dropped_files(self):
        for name in ("kubejs/data/a.json", "kubejs/data/b.json", "kubejs/server_scripts/mine.js"):
            os.makedirs(os.path.dirname(os.path.join(self.dest, name)), exist_ok=True)
            with open(os.path.join(self.dest, name), "w") as f:
                f.write("old")
        make_zip(self.zip, {"kubejs/data/a.json": "new"})
        u.unzip_into(self.zip, self.dest, ["kubejs/data/a.json", "kubejs/data/b.json"], backup=False)
        self.assertEqual(read(os.path.join(self.dest, "kubejs/data/a.json")), "new")
        self.assertFalse(os.path.exists(os.path.join(self.dest, "kubejs/data/b.json")))
        self.assertTrue(os.path.exists(os.path.join(self.dest, "kubejs/server_scripts/mine.js")))

    def test_unzip_backup(self):
        with open(os.path.join(self.dest, "x.toml"), "w") as f:
            f.write("old")
        make_zip(self.zip, {"x.toml": "new", "y.toml": "y"})
        u.unzip_into(self.zip, self.dest, [], backup=True)
        self.assertEqual(read(os.path.join(self.dest, "x.toml")), "new")
        self.assertEqual(read(os.path.join(self.dest, "x.toml.bak")), "old")
        self.assertFalse(os.path.exists(os.path.join(self.dest, "y.toml.bak")))

    def test_unsafe_zip_refused(self):
        make_zip(self.zip, {"ok.txt": "ok", "../evil.txt": "evil"})
        with self.assertRaises(ValueError):
            u.unzip_into(self.zip, self.dest, [], backup=False)
        self.assertFalse(os.path.exists(os.path.join(self.dir, "evil.txt")))
        self.assertFalse(os.path.exists(os.path.join(self.dest, "ok.txt")))

    def test_recorded_path_outside_never_deleted(self):
        outside = os.path.join(self.dir, "keep.txt")
        with open(outside, "w") as f:
            f.write("keep")
        make_zip(self.zip, {"a.txt": "a"})
        u.unzip_into(self.zip, self.dest, ["../keep.txt"], backup=False)
        self.assertTrue(os.path.exists(outside))


class DownloadTest(unittest.TestCase):
    def test_failed_download_leaves_old_file(self):
        with tempfile.TemporaryDirectory() as d:
            dest = os.path.join(d, "forcedtemplateworld.zip")
            with open(dest, "w") as f:
                f.write("old")
            with self.assertRaises(Exception):
                u.download(pathlib.Path(d, "missing.zip").as_uri(), dest)
            self.assertEqual(read(dest), "old")
            self.assertFalse(os.path.exists(dest + ".part"))

    def test_not_a_zip_refused(self):
        with tempfile.TemporaryDirectory() as d:
            src = os.path.join(d, "page.html")
            with open(src, "w") as f:
                f.write("<html>")
            dest = os.path.join(d, "x.zip")
            with self.assertRaises(RuntimeError):
                u.download(pathlib.Path(src).as_uri(), dest)
            self.assertFalse(os.path.exists(dest))
            self.assertFalse(os.path.exists(dest + ".part"))


class RecordTest(unittest.TestCase):
    def test_bad_record_is_empty(self):
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "dungeon-updater.json")
            self.assertEqual(u.load_record(p), {})
            with open(p, "w") as f:
                f.write("{nope")
            self.assertEqual(u.load_record(p), {})

    def test_record_round_trip(self):
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "dungeon-updater.json")
            rec = {"forcedtemplateworld.zip": {"version": "1.0.11", "date": "2026-12-12"}}
            u.save_record(p, rec)
            self.assertEqual(u.load_record(p), rec)
            self.assertFalse(os.path.exists(p + ".part"))


def release(tag, *assets):
    return {"tag_name": tag, "name": tag, "assets": [
        {"name": a, "browser_download_url": f"https://example.invalid/{tag}/{a}", "digest": f"sha256:{tag}-{a}"}
        for a in assets]}


class LatestExtrasTest(unittest.TestCase):
    RELEASES = [
        release("example-dungeon-1.0.9", "forcedtemplateworld.zip", "example-dungeon-kubejs.zip"),
        release("example-dungeon-1.0.10", "forcedtemplateworld.zip", "example-dungeon-kubejs.zip"),
        release("updater-1.1.1", "update_custom_mods.exe", "update_custom_mods", "update_custom_mods.py"),
        release("quick-loot-1.0.3", "quickloot-1.20.1-1.0.3.jar"),
    ]

    def test_latest_extras_picks_newest(self):
        extras = u.latest_extras(self.RELEASES, lambda base: base + ".exe")
        self.assertEqual(extras["forcedtemplateworld.zip"][0], "1.0.10")
        self.assertIn("1.0.10/forcedtemplateworld.zip", extras["forcedtemplateworld.zip"][1])
        self.assertEqual(extras["update_custom_mods.exe"][0], "1.1.1")
        self.assertNotIn("update_custom_mods", extras)
        self.assertNotIn("update_custom_mods.py", extras)
        self.assertNotIn("quickloot-1.20.1-1.0.3.jar", extras)

    def test_latest_extras_has_digest(self):
        extras = u.latest_extras(self.RELEASES, lambda base: base + ".exe")
        self.assertEqual(extras["forcedtemplateworld.zip"][3], "sha256:example-dungeon-1.0.10-forcedtemplateworld.zip")

    def test_latest_mods_unchanged(self):
        mods = u.latest_mods(self.RELEASES)
        self.assertEqual(list(mods), ["quickloot"])
        self.assertEqual(mods["quickloot"][0], "1.0.3")


class StatusTest(unittest.TestCase):
    def test_not_recorded_is_new(self):
        self.assertEqual(u.extra_status(None, "1.0.11", "sha256:a"), "new")

    def test_older_version_different_file_is_out_of_date(self):
        self.assertEqual(u.extra_status({"version": "1.0.10", "sha256": "sha256:a"}, "1.0.11", "sha256:b"), "out of date")

    def test_same_file_in_newer_release_is_up_to_date(self):
        self.assertEqual(u.extra_status({"version": "1.0.10", "sha256": "sha256:a"}, "1.0.11", "sha256:a"), "up to date")

    def test_same_version_is_up_to_date(self):
        self.assertEqual(u.extra_status({"version": "1.0.11"}, "1.0.11", None), "up to date")

    def test_no_digest_falls_back_to_version(self):
        self.assertEqual(u.extra_status({"version": "1.0.10"}, "1.0.11", None), "out of date")


if __name__ == "__main__":
    unittest.main()


class ReplaceSelfTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.me = os.path.join(self.tmp.name, "update_custom_mods.exe")
        self.new = os.path.join(self.tmp.name, ".update_custom_mods-new.exe")
        with open(self.me, "w") as f:
            f.write("old")
        with open(self.new, "w") as f:
            f.write("new")

    def tearDown(self):
        self.tmp.cleanup()

    def test_new_version_takes_the_old_ones_place(self):
        u.replace_self(self.me, self.new)
        self.assertEqual(read(self.me), "new")
        self.assertFalse(os.path.exists(self.new))
        self.assertEqual(read(self.me + ".old"), "old")   # the running one, deleted on the next run

    def test_leftover_old_file_is_replaced(self):
        with open(self.me + ".old", "w") as f:
            f.write("older")
        u.replace_self(self.me, self.new)
        self.assertEqual(read(self.me), "new")
        self.assertEqual(read(self.me + ".old"), "old")

    def test_failed_swap_puts_the_old_one_back(self):
        os.remove(self.new)   # the move of the new file fails
        with self.assertRaises(OSError):
            u.replace_self(self.me, self.new)
        self.assertEqual(read(self.me), "old")
        self.assertFalse(os.path.exists(self.me + ".old"))

    def test_cleanup_deletes_the_old_file(self):
        with open(self.me + ".old", "w") as f:
            f.write("old")
        u.cleanup_old(self.me)
        self.assertFalse(os.path.exists(self.me + ".old"))
        u.cleanup_old(self.me)   # nothing there: no error
