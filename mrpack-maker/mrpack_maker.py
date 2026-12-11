"""mrpack maker: turns a zipped modpack game folder (the folder with mods/, config/, ...) into a Modrinth .mrpack.

Mods that are on Modrinth become downloads in the pack's index; everything else is packed inside it (overrides/).
Before writing, it lists every file that will go in and asks which paths to leave out.

    mrpack_maker [path to .zip or folder] [--yes]
"""
import argparse
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request
import zipfile

__version__ = "1.0.0"

API = "https://api.modrinth.com/v2/version_files"
DEFAULT_MINECRAFT = "1.20.1"
DEFAULT_FORGE = "47.4.29"
TREE_LIMIT = 20

SKIP_FOLDERS = {"logs", "crash-reports", ".cache", "downloads"}
SKIP_FILES = {"usercache.json", "usernamecache.json", ".ds_store", "thumbs.db"}


class NoModsFolder(Exception):
    pass


# ---- Pure parts ----

def find_root(names):
    """The prefix ("" or "Folder/") of the shallowest folder that holds mods/."""
    best = None
    for name in names:
        parts = name.replace("\\", "/").split("/")
        for i, part in enumerate(parts[:-1]):
            if part.lower() == "mods":
                if best is None or i < len(best):
                    best = parts[:i]
                break
    if best is None:
        raise NoModsFolder("No mods/ folder found. Zip the modpack's game folder (the one with mods/ and config/ in it).")
    return "".join(p + "/" for p in best)


def auto_skipped(rel):
    """Launcher junk that never belongs in a pack: logs, crash reports, caches, player name caches."""
    parts = rel.lower().split("/")
    if any(p in SKIP_FOLDERS for p in parts[:-1]):
        return True
    last = parts[-1]
    return last in SKIP_FILES or last.startswith("launcher_")


def _top(rel):
    return rel.split("/", 1)[0] if "/" in rel else ""


def tree_lines(rels, expand):
    """The list shown before asking what to leave out: loose files first, then each top folder with its files.
    Folders with more than TREE_LIMIT files show the first ones unless the folder is in `expand`."""
    expand = {e.lower() for e in expand}
    lines = [r for r in sorted(rels) if not _top(r)]
    folders = {}
    for r in sorted(rels):
        if _top(r):
            folders.setdefault(_top(r), []).append(r)
    for folder in sorted(folders, key=str.lower):
        files = folders[folder]
        lines.append(f"{folder}/  ({plural(len(files), 'file')})")
        shown = files if folder.lower() in expand or len(files) <= TREE_LIMIT else files[:TREE_LIMIT]
        lines.extend("  " + f for f in shown)
        if len(shown) < len(files):
            lines.append(f'  … {len(files) - len(shown)} more (type "more {folder}")')
    return lines


def plural(n, word):
    return f"{n} {word}{'' if n == 1 else 's'}"


def normalise(path):
    return path.strip().strip('"').replace("\\", "/").strip("/").lower()


def exclude(rels, typed):
    """Removes a file, or a folder and everything under it. Returns what's left and how many were removed."""
    target = normalise(typed)
    if not target:
        return list(rels), 0
    left = [r for r in rels if not (r.lower() == target or r.lower().startswith(target + "/"))]
    return left, len(rels) - len(left)


def http_post(url, body):
    req = urllib.request.Request(url, data=json.dumps(body).encode(), method="POST", headers={
        "Content-Type": "application/json",
        "User-Agent": f"mrpack-maker/{__version__}",
    })
    with urllib.request.urlopen(req, timeout=60) as resp:
        return json.load(resp)


def lookup(sha1s, post=http_post, on_error=None):
    """Which jars (by sha1) are on Modrinth: {sha1: {url, sha1, sha512, size}}. {} if Modrinth can't be reached."""
    if not sha1s:
        return {}
    try:
        result = post(API, {"hashes": list(sha1s), "algorithm": "sha1"})
    except (urllib.error.URLError, OSError, ValueError) as e:
        if on_error:
            on_error(e)
        return {}
    found = {}
    for sha1 in sha1s:
        version = result.get(sha1) if isinstance(result, dict) else None
        for f in (version or {}).get("files", []):
            if f.get("hashes", {}).get("sha1") == sha1 and f.get("url"):
                found[sha1] = {"url": f["url"], "sha1": sha1, "sha512": f["hashes"].get("sha512"),
                               "size": f.get("size")}
                break
    return {k: v for k, v in found.items() if v["sha512"] and v["size"] is not None}


def is_mod_jar(rel):
    return rel.lower().startswith("mods/") and rel.lower().endswith(".jar") and rel.count("/") == 1


def build_index(name, version, files, found, minecraft=DEFAULT_MINECRAFT, forge=DEFAULT_FORGE):
    """The modrinth.index.json contents, and the files that go in overrides/."""
    entries, overrides = [], []
    for rel, data in files:
        info = found.get(hashlib.sha1(data).hexdigest()) if is_mod_jar(rel) else None
        if info:
            entries.append({
                "path": rel,
                "hashes": {"sha1": info["sha1"], "sha512": info["sha512"]},
                "downloads": [info["url"]],
                "fileSize": info["size"],
                "env": {"client": "required", "server": "required"},
            })
        else:
            overrides.append((rel, data))
    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": version,
        "name": name,
        "files": entries,
        "dependencies": {"minecraft": minecraft, "forge": forge},
    }
    return index, overrides


# ---- Reading the input ----

class Source:
    """The files of a zip or a folder, by their path inside it."""

    def __init__(self, path):
        self.path = path
        self.zip = None
        if os.path.isdir(path):
            self.names = []
            for dirpath, _, filenames in os.walk(path):
                for f in filenames:
                    full = os.path.join(dirpath, f)
                    self.names.append(os.path.relpath(full, path).replace(os.sep, "/"))
        else:
            self.zip = zipfile.ZipFile(path)
            self.names = [n for n in self.zip.namelist() if not n.endswith("/")]

    def read(self, name):
        if self.zip:
            return self.zip.read(name)
        with open(os.path.join(self.path, *name.split("/")), "rb") as f:
            return f.read()


# ---- The interactive part ----

def ask(prompt, default, yes):
    if yes:
        return default
    try:
        answer = input(prompt).strip()
    except EOFError:
        return default
    return answer or default


def print_tree(rels, expand):
    print()
    for line in tree_lines(rels, expand):
        print("  " + line)
    print(f"\n  {plural(len(rels), 'file')} in total.\n")


def main(argv=None):
    parser = argparse.ArgumentParser(description="Turn a zipped modpack folder into a Modrinth .mrpack.")
    parser.add_argument("input", nargs="?", help="the modpack .zip (or folder)")
    parser.add_argument("--yes", action="store_true", help="don't ask anything: leave nothing out, use the defaults")
    parser.add_argument("--version", action="version", version=f"mrpack maker {__version__}")
    args = parser.parse_args(argv)

    print(f"mrpack maker {__version__}")
    path = args.input or ask("Path to your modpack .zip (or folder): ", "", args.yes).strip('"').strip("'")
    if not path or not os.path.exists(path):
        print(f"Can't find '{path}'." if path else "No path given.")
        return 1
    try:
        source = Source(path)
    except zipfile.BadZipFile:
        print(f"'{path}' isn't a zip file or a folder.")
        return 1
    try:
        root = find_root(source.names)
    except NoModsFolder as e:
        print(e)
        return 1

    rels = [n[len(root):] for n in source.names if n.startswith(root) and n[len(root):]]
    skipped = [r for r in rels if auto_skipped(r)]
    rels = [r for r in rels if not auto_skipped(r)]
    if root:
        print(f"Modpack folder inside the zip: {root.rstrip('/')}")
    if skipped:
        print(f"Skipped automatically ({plural(len(skipped), 'file')}): logs, crash reports, caches and launcher files.")
    print("These files will go into the pack:")
    expand = set()
    print_tree(rels, expand)

    if not args.yes:
        print('Type the path of anything to leave out (a folder leaves out everything in it),')
        print('"more <folder>" to see a whole folder, or just press Enter when done.')
        while True:
            try:
                typed = input("Leave out: ").strip()
            except EOFError:
                break
            if not typed:
                break
            if typed.lower().startswith("more "):
                folder = normalise(typed[5:])
                expand.add(folder)
                print_tree(rels, expand)
                continue
            rels, removed = exclude(rels, typed)
            if removed:
                print(f"  Left out {plural(removed, 'file')}.")
            else:
                print(f"  Not found: {typed} (try again, or press Enter when done)")
        print("Final list:")
        print_tree(rels, expand)

    stem = os.path.splitext(os.path.basename(os.path.normpath(path)))[0]
    name = ask(f"Pack name [{stem}]: ", stem, args.yes)
    version = ask("Pack version [1.0.0]: ", "1.0.0", args.yes)
    out = os.path.join(os.path.dirname(os.path.abspath(path)), f"{name}-{version}.mrpack")
    if ask(f"Make {out}? [Y/n] ", "y", args.yes).lower() not in ("y", "yes"):
        print("Nothing written.")
        return 0

    files = [(r, source.read(root + r)) for r in rels]
    jars = {hashlib.sha1(d).hexdigest(): r for r, d in files if is_mod_jar(r)}
    if jars:
        print(f"Looking up {len(jars)} mods on Modrinth...")
    found = lookup(list(jars), on_error=lambda e: print(
        f"  Couldn't reach Modrinth ({e}). Every mod will be packed inside instead; the pack still works."))
    index, overrides = build_index(name, version, files, found)
    sha512s = {}
    for r, d in files:
        if is_mod_jar(r) and hashlib.sha1(d).hexdigest() in found:
            sha512s[r] = hashlib.sha512(d).hexdigest()
    for entry in index["files"]:  # trust only what matches the file we actually have
        if entry["hashes"]["sha512"] != sha512s.get(entry["path"]):
            entry["hashes"]["sha512"] = sha512s[entry["path"]]

    tmp = out + ".part"
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        for r, d in overrides:
            z.writestr("overrides/" + r, d)
    os.replace(tmp, out)

    bundled = sorted(r[5:] for r, _ in overrides if is_mod_jar(r))
    print()
    print(f"Done: {out}")
    print(f"  {plural(len(index['files']), 'mod')} downloaded from Modrinth when the pack is installed.")
    if bundled:
        print(f"  {plural(len(bundled), 'mod')} packed inside:")
        for b in bundled:
            print("    " + b)
    print(f"  {plural(len(overrides) - len(bundled), 'other file')} packed inside (configs, datapacks, ...).")
    print(f"  Minecraft {index['dependencies']['minecraft']}, Forge {index['dependencies']['forge']}.")
    return 0


def own_window():
    """True when double-clicked on Windows: the console window was opened just for us and closes when we exit."""
    if os.name != "nt":
        return False
    try:
        import ctypes
        ids = (ctypes.c_uint * 16)()
        count = ctypes.windll.kernel32.GetConsoleProcessList(ids, 16)
    except Exception:
        return False
    return 0 < count <= (2 if getattr(sys, "frozen", False) else 1)


if __name__ == "__main__":
    started_without_path = len(sys.argv) == 1
    try:
        code = main()
    except KeyboardInterrupt:
        print("\nCancelled.")
        code = 1
    # Double-clicked (Windows), or opened with no path (a Linux file manager's "Run in Terminal"): keep the
    # window open so the output can be read.
    if (own_window() or started_without_path) and sys.stdin and sys.stdin.isatty():
        try:
            input("Press Enter to close...")
        except (EOFError, KeyboardInterrupt):
            pass
    sys.exit(code)
