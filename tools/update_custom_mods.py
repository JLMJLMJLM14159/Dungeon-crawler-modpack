#!/usr/bin/env python3
"""
Updates the Dungeon Crawler modpack's own mods (Endless Generation, Mana Charms, Quick Loot, ...) from the GitHub
releases of JLMJLMJLM14159/Dungeon-crawler-modpack.

Put this file in your instance's root folder (the one with the `mods` folder in it) and run it with the game closed:

    python update_custom_mods.py            (or double-click it on Windows)
    python update_custom_mods.py --check    (only say what's out of date or missing, change nothing)

For every custom mod jar in mods/ (e.g. mods/manacharms-1.20.1-1.1.0.jar) it looks for a newer release. If there is
one, it downloads the new jar first and only then deletes the old one. Custom mods that have a release but aren't
installed are listed, and it asks before installing each one. Other mods are never touched.
(If it's put inside the mods folder itself, it uses that folder.) Needs only Python 3 (no extra packages).
"""
import json
import os
import re
import sys
import urllib.request

REPO = "JLMJLMJLM14159/Dungeon-crawler-modpack"
API = f"https://api.github.com/repos/{REPO}/releases?per_page=100"
HEADERS = {"User-Agent": "dungeon-crawler-mod-updater", "Accept": "application/vnd.github+json"}
# Custom mod jars are named <modid>-1.20.1-<version>.jar
JAR = re.compile(r"^([a-z0-9_]+)-1\.20\.1-(\d+(?:\.\d+)*)\.jar$")


def version_key(v):
    return tuple(int(p) for p in v.split("."))


def get_json(url):
    req = urllib.request.Request(url, headers=HEADERS)
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r), r.headers.get("Link", "")


def latest_releases():
    """{modid: (version, jar name, download url, mod name)} for the newest release of each custom mod."""
    latest = {}
    url = API
    while url:
        releases, link = get_json(url)
        for rel in releases:
            if rel.get("draft") or rel.get("prerelease"):
                continue
            for asset in rel.get("assets", []):
                m = JAR.match(asset["name"])
                if not m:
                    continue
                modid, ver = m.groups()
                if modid not in latest or version_key(ver) > version_key(latest[modid][0]):
                    title = (rel.get("name") or rel["tag_name"]).strip()
                    name = re.sub(r"\s+v?" + re.escape(ver) + r"$", "", title) or modid  # "Mana Charms 1.2.0" -> "Mana Charms"
                    latest[modid] = (ver, asset["name"], asset["browser_download_url"], name)
        nxt = re.search(r'<([^>]+)>;\s*rel="next"', link)
        url = nxt.group(1) if nxt else None
    return latest


def download(url, dest):
    tmp = dest + ".part"
    req = urllib.request.Request(url, headers={"User-Agent": HEADERS["User-Agent"]})
    with urllib.request.urlopen(req, timeout=120) as r, open(tmp, "wb") as f:
        while True:
            chunk = r.read(65536)
            if not chunk:
                break
            f.write(chunk)
    with open(tmp, "rb") as f:
        if f.read(2) != b"PK":  # a jar is a zip
            os.remove(tmp)
            raise RuntimeError("the download isn't a jar")
    os.replace(tmp, dest)


def main():
    check_only = "--check" in sys.argv
    here = os.path.dirname(os.path.abspath(__file__))
    folder = os.path.join(here, "mods")
    if not os.path.isdir(folder):
        if os.path.basename(here).lower() == "mods" or any(JAR.match(n) for n in os.listdir(here)):
            folder = here  # the script was put inside the mods folder
        else:
            print(f"No mods folder next to this script ({here}). Put it in the modpack's root folder.")
            return 1
    print("Mods folder:", folder)
    try:
        latest = latest_releases()
    except Exception as e:
        print(f"Couldn't reach GitHub: {e}")
        return 1

    installed = {}  # modid -> [(version, filename)]
    for name in os.listdir(folder):
        m = JAR.match(name)
        if m and m.group(1) in latest:
            installed.setdefault(m.group(1), []).append((m.group(2), name))

    updated = failed = added = 0
    for modid in sorted(installed):
        have = sorted(installed[modid], key=lambda t: version_key(t[0]))
        newest_have = have[-1][0]
        ver, jar, url, _ = latest[modid]
        if version_key(newest_have) >= version_key(ver) and len(have) == 1:
            print(f"  up to date   {modid} {newest_have}")
            continue
        if version_key(newest_have) >= version_key(ver):
            # Two versions of the same mod: keep the newest, remove the rest.
            print(f"  duplicates   {modid}: keeping {have[-1][1]}")
            if not check_only:
                for _, old in have[:-1]:
                    os.remove(os.path.join(folder, old))
                    print(f"               deleted {old}")
            continue
        print(f"  OUT OF DATE  {modid} {newest_have} -> {ver}")
        if check_only:
            continue
        try:
            download(url, os.path.join(folder, jar))
        except Exception as e:
            print(f"               download failed ({e}); kept the old version")
            failed += 1
            continue
        for _, old in have:
            if old != jar:
                os.remove(os.path.join(folder, old))
                print(f"               deleted {old}")
        print(f"               downloaded {jar}")
        updated += 1

    missing = sorted(m for m in latest if m not in installed)
    if missing:
        print()
        interactive = sys.stdin is not None and sys.stdin.isatty()
        for modid in missing:
            ver, jar, url, name = latest[modid]
            print(f"  NOT INSTALLED  {name} ({modid} {ver})")
            if check_only:
                continue
            if not interactive:
                print("                 (no terminal to ask in; skipped)")
                continue
            try:
                answer = input(f"  Mod {name} is not installed, do you want to install it? (y/N) ").strip().lower()
            except EOFError:
                answer = ""
            if answer not in ("y", "yes"):
                continue
            try:
                download(url, os.path.join(folder, jar))
                print(f"                 downloaded {jar}")
                added += 1
            except Exception as e:
                print(f"                 download failed ({e})")
                failed += 1

    print()
    if check_only:
        print("Check only: nothing was changed.")
    else:
        print(f"Done: {updated} updated, {added} installed" + (f", {failed} failed" if failed else "") + ".")
    return 1 if failed else 0


if __name__ == "__main__":
    code = main()
    if os.name == "nt" and sys.stdin and sys.stdin.isatty():
        input("Press Enter to close...")  # keep the window open when double-clicked
    sys.exit(code)
