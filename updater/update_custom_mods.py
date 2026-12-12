#!/usr/bin/env python3
"""
Updates the Dungeon Crawler modpack's own mods (Endless Generation, Mana Charms, Quick Loot, ...) from the GitHub
releases of JLMJLMJLM14159/Dungeon-crawler-modpack.

Put this file (or update_custom_mods.exe, the Windows build from the "Mod Updater" release) in your instance's root
folder (the one with the `mods` folder in it) and run it with the game closed:

    python update_custom_mods.py            (or double-click it / the exe on Windows)
    python update_custom_mods.py --check    (only say what's out of date or missing, change nothing)
    update_custom_mods.exe [--check]        (the exe, from a terminal)

It asks (y/N) before every change:
- custom mod jars in mods/ with a newer release are updated (new jar downloaded first, old one deleted after);
  custom mods that have a release but aren't installed can be installed. Other mods are never touched.
- the example dungeon's KubeJS files (unzipped into the instance folder), base template world (config/) and configs
  (config/, old files kept as .bak), a newer version of this updater (it replaces itself) and the mrpack maker.
What it installed besides mods is recorded in dungeon-updater.json in the instance folder.
    --check   only say what's out of date or missing, change nothing
    --yes     answer yes to everything
(If it's put inside the mods folder itself, it uses that folder.) Needs only Python 3 (no extra packages).
"""
import json
import os
import re
import sys
import urllib.request
from datetime import date

__version__ = "1.3.0"  # the release workflow checks this against the updater-<version> tag

REPO = "JLMJLMJLM14159/Dungeon-crawler-modpack"
API = f"https://api.github.com/repos/{REPO}/releases?per_page=100"
HEADERS = {"User-Agent": "dungeon-crawler-mod-updater", "Accept": "application/vnd.github+json"}
# Custom mod jars are named <modid>-1.20.1-<version>.jar
RECORD = "dungeon-updater.json"  # in the instance folder: what non-mod downloads are installed
JAR = re.compile(r"^([a-z0-9_]+)-1\.20\.1-(\d+(?:\.\d+)*)\.jar$")


def version_key(v):
    return tuple(int(p) for p in v.split("."))


def get_json(url):
    headers = dict(HEADERS)
    if os.environ.get("GITHUB_TOKEN"):  # optional: a token raises GitHub's rate limit (used by the release builds)
        headers["Authorization"] = "Bearer " + os.environ["GITHUB_TOKEN"]
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r), r.headers.get("Link", "")


def fetch_releases():
    """Every published release (all pages)."""
    out, url = [], API
    while url:
        releases, link = get_json(url)
        out.extend(r for r in releases if not (r.get("draft") or r.get("prerelease")))
        nxt = re.search(r'<([^>]+)>;\s*rel="next"', link)
        url = nxt.group(1) if nxt else None
    return out


def latest_mods(releases):
    """{modid: (version, jar name, download url, mod name)} for the newest release of each custom mod."""
    latest = {}
    for rel in releases:
        for asset in rel.get("assets", []):
            m = JAR.match(asset["name"])
            if not m:
                continue
            modid, ver = m.groups()
            if modid not in latest or version_key(ver) > version_key(latest[modid][0]):
                title = (rel.get("name") or rel["tag_name"]).strip()
                name = re.sub(r"\s+v?" + re.escape(ver) + r"$", "", title) or modid  # "Mana Charms 1.2.0" -> "Mana Charms"
                latest[modid] = (ver, asset["name"], asset["browser_download_url"], name)
    return latest


# Non-mod downloads, by release asset name, and how each is put in place.
EXTRAS = {
    "example-dungeon-kubejs.zip": "unzip-instance",   # unzipped into the instance folder (kubejs/...)
    "forcedtemplateworld.zip": "config-file",         # replaces config/forcedtemplateworld.zip
    "example-dungeon-configs.zip": "unzip-config",    # unzipped into config/, old files kept as .bak
}
EXTRA_NAMES = {
    "example-dungeon-kubejs.zip": "Example dungeon KubeJS files",
    "forcedtemplateworld.zip": "Base template world",
    "example-dungeon-configs.zip": "Example dungeon configs (Starter Kit, TES)",
}
TOOLS = {"update_custom_mods": "Mod Updater", "mrpack_maker": "mrpack maker"}
TAG = re.compile(r"^(.+)-(\d+(?:\.\d+)*)$")


def program_name(base):
    """The file name of a tool for the way this updater is running: Windows exe, Linux program or Python script."""
    if getattr(sys, "frozen", False):
        return base + ".exe" if os.name == "nt" else base
    return base + ".py"


def latest_extras(releases, name_for=program_name):
    """{asset name: (version, download url, release title, sha256 digest or None)} for the newest release of each
    non-mod download."""
    wanted = set(EXTRAS) | {name_for(base) for base in TOOLS}
    latest = {}
    for rel in releases:
        m = TAG.match(rel.get("tag_name", ""))
        if not m:
            continue
        ver = m.group(2)
        for asset in rel.get("assets", []):
            name = asset["name"]
            if name in wanted and (name not in latest or version_key(ver) > version_key(latest[name][0])):
                latest[name] = (ver, asset["browser_download_url"], (rel.get("name") or rel["tag_name"]).strip(),
                                asset.get("digest"))
    return latest


def extra_status(entry, ver, digest):
    """"new", "out of date" or "up to date" for a non-mod download, given its record entry (or None).
    The same file in a newer release (same sha256) counts as up to date, so nothing is reinstalled for nothing."""
    if not entry or not entry.get("version"):
        return "new"
    if digest and entry.get("sha256") == digest:
        return "up to date"
    return "up to date" if version_key(entry["version"]) >= version_key(ver) else "out of date"


def load_record(path):
    """The record of installed non-mod downloads; {} if there isn't one or it can't be read."""
    try:
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        return data if isinstance(data, dict) else {}
    except FileNotFoundError:
        return {}
    except (OSError, ValueError) as e:
        print(f"  (couldn't read {os.path.basename(path)}: {e}; starting a new one)")
        return {}


def save_record(path, record):
    tmp = path + ".part"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(record, f, indent=2, sort_keys=True)
        f.write("\n")
    os.replace(tmp, path)


def _inside(dest, rel):
    """The full path of rel inside dest, or None if rel would leave dest."""
    rel = rel.replace("\\", "/")
    if not rel or rel.startswith("/") or re.match(r"^[A-Za-z]:", rel) or ".." in rel.split("/"):
        return None
    full = os.path.realpath(os.path.join(dest, rel))
    root = os.path.realpath(dest)
    return full if full.startswith(root + os.sep) else None


def unzip_into(zip_path, dest, old_files, backup):
    """Unzips into dest and returns the files written (relative, sorted). Files in old_files that the new zip
    doesn't have are deleted (only inside dest). With backup, a file about to be overwritten is copied to .bak.
    Refuses the whole zip, writing nothing, if any entry would land outside dest."""
    import shutil
    import zipfile
    with zipfile.ZipFile(zip_path) as z:
        entries = [i for i in z.infolist() if not i.is_dir()]
        targets = []
        for info in entries:
            full = _inside(dest, info.filename)
            if full is None:
                raise ValueError(f"unsafe path in zip: {info.filename}")
            targets.append((info, full))
        written = []
        for info, full in targets:
            os.makedirs(os.path.dirname(full), exist_ok=True)
            if backup and os.path.isfile(full):
                shutil.copy2(full, full + ".bak")
            with z.open(info) as src, open(full + ".part", "wb") as out:
                shutil.copyfileobj(src, out)
            os.replace(full + ".part", full)
            written.append(info.filename.replace("\\", "/"))
    for rel in old_files:
        if rel in written:
            continue
        full = _inside(dest, rel)
        if full and os.path.isfile(full):
            os.remove(full)
    return sorted(written)


def download(url, dest, must_be_zip=True):
    """Downloads to dest.part and only then renames it to dest, so a failed download never replaces anything."""
    tmp = dest + ".part"
    req = urllib.request.Request(url, headers={"User-Agent": HEADERS["User-Agent"]})
    try:
        with urllib.request.urlopen(req, timeout=120) as r, open(tmp, "wb") as f:
            while True:
                chunk = r.read(65536)
                if not chunk:
                    break
                f.write(chunk)
        if must_be_zip:
            with open(tmp, "rb") as f:
                if f.read(2) != b"PK":  # jars and zips are zips
                    raise RuntimeError("the download isn't a zip or jar")
    except BaseException:
        if os.path.exists(tmp):
            os.remove(tmp)
        raise
    os.replace(tmp, dest)


def ask(question, auto_yes, interactive):
    if auto_yes:
        print(f"  {question} yes (--yes)")
        return True
    if not interactive:
        print("                 (no terminal to ask in; skipped)")
        return False
    try:
        answer = input(f"  {question} (y/N) ").strip().lower()
    except EOFError:
        answer = ""
    return answer in ("y", "yes")


def make_executable(path):
    if os.name != "nt" and not path.endswith(".py"):
        os.chmod(path, 0o755)


def replace_self(me, new):
    """
    Puts the downloaded new version (new) in place of this running updater (me). A running exe can't be overwritten
    on Windows but it can be renamed, so this one moves aside to <me>.old (deleted on the next run) first. If the swap
    fails, the old one is put back.
    """
    old = me + ".old"
    if os.path.exists(old):
        os.remove(old)
    os.replace(me, old)
    try:
        os.replace(new, me)
    except OSError:
        os.replace(old, me)
        raise


def cleanup_old(me):
    """Deletes the version that replace_self moved aside last time, if it's there."""
    try:
        os.remove(me + ".old")
    except OSError:
        pass


def install_extra(asset, url, ver, instance, here, record):
    """Puts one non-mod download in its place and returns its new record entry."""
    kind = EXTRAS.get(asset)
    entry = {"version": ver, "date": date.today().isoformat()}
    if kind in ("unzip-instance", "unzip-config"):
        dest = instance if kind == "unzip-instance" else os.path.join(instance, "config")
        os.makedirs(dest, exist_ok=True)
        tmp = os.path.join(instance, ".dungeon-updater-" + asset)
        download(url, tmp)
        try:
            old = record.get(asset, {}).get("files", [])
            entry["files"] = unzip_into(tmp, dest, old, backup=(kind == "unzip-config"))
        finally:
            os.remove(tmp)
        where = "the instance folder" if kind == "unzip-instance" else "config"
        print(f"                 installed {len(entry['files'])} files into {where}")
    elif kind == "config-file":
        os.makedirs(os.path.join(instance, "config"), exist_ok=True)
        download(url, os.path.join(instance, "config", asset))
        print(f"                 saved config/{asset}")
    elif asset.startswith("mrpack_maker"):
        dest = os.path.join(here, asset)
        download(url, dest, must_be_zip=False)
        make_executable(dest)
        print(f"                 saved {asset}")
    return entry


def main():
    check_only = "--check" in sys.argv
    auto_yes = "--yes" in sys.argv
    interactive = sys.stdin is not None and sys.stdin.isatty()
    if getattr(sys, "frozen", False):
        me = os.path.abspath(sys.executable)  # the exe: its own path, not the unpack folder
    else:
        me = os.path.abspath(__file__)
    here = os.path.dirname(me)
    cleanup_old(me)
    folder = os.path.join(here, "mods")
    if not os.path.isdir(folder):
        if os.path.basename(here).lower() == "mods" or any(JAR.match(n) for n in os.listdir(here)):
            folder = here  # the script was put inside the mods folder
        else:
            print(f"No mods folder next to this script ({here}). Put it in the modpack's root folder.")
            return 1
    instance = os.path.dirname(folder)
    print(f"Dungeon Crawler mod updater {__version__}")
    print("Mods folder:", folder)
    try:
        releases = fetch_releases()
    except Exception as e:
        print(f"Couldn't reach GitHub: {e}")
        return 1
    latest = latest_mods(releases)

    installed = {}  # modid -> [(version, filename)]
    for name in os.listdir(folder):
        m = JAR.match(name)
        if m and m.group(1) in latest:
            installed.setdefault(m.group(1), []).append((m.group(2), name))

    updated = failed = added = 0
    for modid in sorted(installed):
        have = sorted(installed[modid], key=lambda t: version_key(t[0]))
        newest_have = have[-1][0]
        ver, jar, url, name = latest[modid]
        if version_key(newest_have) >= version_key(ver) and len(have) == 1:
            print(f"  up to date     {modid} {newest_have}")
            continue
        if version_key(newest_have) >= version_key(ver):
            # Two versions of the same mod: keep the newest, remove the rest.
            print(f"  duplicates     {modid}: keeping {have[-1][1]}")
            if not check_only:
                for _, old in have[:-1]:
                    os.remove(os.path.join(folder, old))
                    print(f"                 deleted {old}")
            continue
        print(f"  OUT OF DATE    {name} ({modid} {newest_have} -> {ver})")
        if check_only or not ask(f"Update {name} to {ver}?", auto_yes, interactive):
            continue
        try:
            download(url, os.path.join(folder, jar))
        except Exception as e:
            print(f"                 download failed ({e}); kept the old version")
            failed += 1
            continue
        for _, old in have:
            if old != jar:
                os.remove(os.path.join(folder, old))
                print(f"                 deleted {old}")
        print(f"                 downloaded {jar}")
        updated += 1

    missing = sorted(m for m in latest if m not in installed)
    if missing:
        print()
        for modid in missing:
            ver, jar, url, name = latest[modid]
            print(f"  NOT INSTALLED  {name} ({modid} {ver})")
            if check_only or not ask(f"Mod {name} is not installed, do you want to install it?", auto_yes, interactive):
                continue
            try:
                download(url, os.path.join(folder, jar))
                print(f"                 downloaded {jar}")
                added += 1
            except Exception as e:
                print(f"                 download failed ({e})")
                failed += 1

    # Everything that isn't a mod: the example dungeon's files and the tools.
    record_path = os.path.join(instance, RECORD)
    record = load_record(record_path)
    extras = latest_extras(releases)
    others = 0
    print()
    print(f"Other downloads (recorded in {RECORD}):")
    for asset in list(EXTRAS) + [program_name(base) for base in TOOLS]:
        if asset not in extras:
            continue
        ver, url, _, digest = extras[asset]
        base = asset.split(".")[0]
        label = EXTRA_NAMES.get(asset) or TOOLS.get(base, asset)
        entry = {"version": __version__} if base == "update_custom_mods" else record.get(asset)
        status = extra_status(entry, ver, digest)
        have = entry.get("version") if entry else None
        if status == "up to date":
            print(f"  up to date     {label} {have}")
            continue
        print(f"  {status.upper():<13}  {label} " + (f"{have} -> {ver}" if have else ver))
        if check_only:
            continue
        if base == "update_custom_mods":
            if not ask(f"Update the Mod Updater to {ver}? It replaces this one.", auto_yes, interactive):
                continue
            tmp = os.path.join(here, ".update_custom_mods-new" + asset[len(base):])
            try:
                download(url, tmp, must_be_zip=False)
                make_executable(tmp)
                replace_self(me, tmp)
                print(f"                 updated to {ver}: it's used from the next run")
                others += 1
            except Exception as e:
                print(f"                 update failed ({e}); kept this version")
                failed += 1
                if os.path.exists(tmp):
                    os.remove(tmp)
            continue
        if asset == "example-dungeon-configs.zip":
            question = (f"Install {label} {ver}? It replaces your Starter Kit kit and TES config files "
                        f"(the old ones are kept as .bak).")
        elif asset == "forcedtemplateworld.zip":
            question = f"Install {label} {ver}? It replaces config/forcedtemplateworld.zip (your worlds aren't touched)."
        else:
            question = f"Install {label} {ver}?"
        if not ask(question, auto_yes, interactive):
            continue
        try:
            record[asset] = install_extra(asset, url, ver, instance, here, record)
            if digest:
                record[asset]["sha256"] = digest
            save_record(record_path, record)
            others += 1
        except Exception as e:
            print(f"                 failed ({e}); nothing was changed for it")
            failed += 1

    print()
    if check_only:
        print("Check only: nothing was changed.")
    else:
        print(f"Done: {updated} updated, {added} installed, {others} other downloads"
              + (f", {failed} failed" if failed else "") + ".")
    return 1 if failed else 0


def own_window():
    """True when double-clicked on Windows: the console window was opened just for us and closes when we exit.
    Run from a terminal, the terminal shares the console, so there are more processes attached to it."""
    if os.name != "nt":
        return False
    try:
        import ctypes
        ids = (ctypes.c_uint * 16)()
        count = ctypes.windll.kernel32.GetConsoleProcessList(ids, 16)
    except Exception:
        return False
    # The exe is a small launcher plus the real program: two processes of our own.
    return 0 < count <= (2 if getattr(sys, "frozen", False) else 1)


if __name__ == "__main__":
    try:
        code = main()
    except KeyboardInterrupt:
        print("\nCancelled.")
        code = 1
    if own_window() and sys.stdin and sys.stdin.isatty():
        try:
            input("Press Enter to close...")  # keep the window open so the output can be read
        except (EOFError, KeyboardInterrupt):
            pass
    sys.exit(code)
