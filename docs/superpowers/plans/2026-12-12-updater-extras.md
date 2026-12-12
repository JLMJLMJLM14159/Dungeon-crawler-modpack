# Mod Updater 1.2.0 (non-mod downloads) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The updater also installs the example dungeon's files, its own new version and the mrpack maker, asking before every change, and records what it installed in `dungeon-updater.json`.

**Architecture:** Stays one file (`updater/update_custom_mods.py`, PyInstaller builds it as now). The GitHub release list is fetched once and split into mods (as now) and extras (by asset name). Small pure helpers do record I/O, safe unzipping and asking; `main()` wires them.

**Tech Stack:** Python 3 standard library only (json, zipfile, shutil, urllib), unittest, PyInstaller via `.github/scripts/build-tool.sh`.

**Spec:** docs/superpowers/specs/2026-12-12-updater-extras-design.md

## Global Constraints

- `__version__ = "1.2.0"`; no third-party packages.
- Record file: `<instance>/dungeon-updater.json`, `<instance>` = the folder holding `mods`.
- Every install or replacement asks `(y/N)`; `--yes` answers yes to all; `--check` changes nothing; no terminal → nothing installed.
- Never writes outside the instance folder (the updater/mrpack downloads go next to the running program, which is in the instance folder); never deletes a file it didn't record.

## Review Focus

- A zip entry with `..` or an absolute path → refused, nothing written outside → `test_unsafe_zip_refused` (Task 1).
- `dungeon-updater.json` missing or not valid JSON → treated as empty, a warning printed, not a crash → `test_bad_record_is_empty` (Task 1).
- A download that fails half-way → old files untouched, record not updated → downloads go to `<name>.part` first and are renamed (Task 2 Step 3 checks an unreachable URL).
- Saying no to a KubeJS update → nothing deleted or written, record unchanged → Task 2 Step 4.
- A KubeJS file the user edited that the new zip still has → overwritten (it's the dungeon's file); the README says so (Task 3).

---

### Task 1: Pure helpers

**Files:** Modify `updater/update_custom_mods.py`; Create `updater/test_update_custom_mods.py`

**Produces:**
- `EXTRAS: dict[str, str]` asset name → how it's placed: `"example-dungeon-kubejs.zip": "unzip-instance"`, `"forcedtemplateworld.zip": "config-file"`, `"example-dungeon-configs.zip": "unzip-config"`
- `program_name(base: str) -> str`: `base + ".exe"` (frozen, Windows), `base` (frozen, other), `base + ".py"` (script)
- `latest_extras(releases: list, suffix_name) -> dict[str, tuple[str, str, str]]`: asset → (version from the tag `<folder>-<version>`, download url, release title), newest version wins; includes `program_name("update_custom_mods")` and `program_name("mrpack_maker")`
- `load_record(path) -> dict` / `save_record(path, record) -> None` (writes `<path>.part`, then `os.replace`)
- `unzip_into(zip_path, dest, old_files: list[str], backup: bool) -> list[str]`: extracts, returns the relative paths written; deletes each of `old_files` not in the new list (if it exists, inside `dest`); with `backup`, copies an existing file to `<file>.bak` before overwriting; raises `ValueError` before writing anything if any entry is unsafe.

- [ ] **Step 1: Tests** (unittest, temp dirs, zips built in the test):
  - `test_unzip_writes_and_lists` → files exist, return value is the sorted list of file paths (no dirs)
  - `test_unzip_deletes_dropped_files` → old list `["kubejs/data/a.json","kubejs/data/b.json"]`, new zip has only `a.json` → `b.json` gone; an unrecorded `kubejs/server_scripts/mine.js` still there
  - `test_unzip_backup` → existing `x.toml` with "old" → `x.toml.bak` has "old", `x.toml` new
  - `test_unsafe_zip_refused` → entry `../evil.txt` → `ValueError`, nothing written
  - `test_bad_record_is_empty` → file containing `{nope` → `{}`; missing file → `{}`
  - `test_record_round_trip`
  - `test_latest_extras_picks_newest` → two fake releases `example-dungeon-1.0.9`/`1.0.10` with `forcedtemplateworld.zip` → version `"1.0.10"`; `updater-1.1.1` with `update_custom_mods.exe`, `update_custom_mods`, `update_custom_mods.py` → only the current program's name is included
- [ ] **Step 2:** `cd updater && python3 -m unittest -v` → fails (names missing).
- [ ] **Step 3:** Implement. Refactor `latest_releases()` into `fetch_releases() -> list` + `latest_mods(releases) -> dict` (same result as today).
- [ ] **Step 4:** `python3 -m unittest -v` → all pass.
- [ ] **Step 5:** Commit "Updater: helpers for non-mod downloads".

### Task 2: Wire it into the run

**Files:** Modify `updater/update_custom_mods.py`, `updater/smoke_test.sh`

- [ ] **Step 1:** `ask(question, auto_yes, interactive) -> bool`; mod updates now ask (`Mod X 1.0 -> 1.1: update? (y/N)`) unless `--yes`. Extras section after mods, one line each: `up to date` / `NEW` / `OUT OF DATE a -> b`, then the question; configs question warns "replaces your Starter Kit and TES config files (the old ones are kept as .bak)". The updater itself: compared with `__version__`, saved as `update_custom_mods-<version>[.exe]` next to the program, with a line saying to swap them. mrpack maker saved next to the program. Record updated after each successful install: `{asset: {"version", "date", "files"?}}`.
- [ ] **Step 2:** Downloads go to `<target>.part`, renamed on success (existing `download()` behaviour checked/extended).
- [ ] **Step 3:** Fake instance (`mods/` empty) under the scratchpad, `python3 update_custom_mods.py --yes` against the real GitHub. Expected: `kubejs/data/endlessgeneration/...`, `kubejs/assets/.../panorama_0.png`, `config/forcedtemplateworld.zip`, `config/serilum/starterkit/kits/Default.txt`, `mrpack_maker.py`, `dungeon-updater.json` listing all three zips at 1.0.10 and mrpack 1.0.0. Second run: everything "up to date", nothing written.
- [ ] **Step 4:** Edit the record to `example-dungeon-kubejs.zip` version 1.0.9 with an extra `kubejs/data/old.json` (file created) → run, answer `n` (via `script -qc`): nothing changes; run `--yes`: `old.json` deleted, record back to 1.0.10.
- [ ] **Step 5:** `smoke_test.sh` also greps `Example dungeon` in the `--check` output. Commit "Updater 1.2.0: example dungeon files, tools, ask before every change".

### Task 3: Release

**Files:** Modify `updater/update_custom_mods.py` (version), `README.md` (updater section), Create `release-notes/updater-1.2.0.md`

- [ ] **Step 1:** README: what it now installs and where, `--yes`, the record file, that dungeon KubeJS files are overwritten on update (your own scripts aren't).
- [ ] **Step 2:** Local `.github/scripts/build-tool.sh updater 1.2.0 <out>` passes (tests + smoke). Push; workflow green; release has `.exe`, Linux program, `.py`; the downloaded Linux program's `--check` lists the extras.
- [ ] **Step 3:** Download page: both Mod Updater cards → 1.2.0 (new zips, sizes, hashes, a line about the new behaviour).
