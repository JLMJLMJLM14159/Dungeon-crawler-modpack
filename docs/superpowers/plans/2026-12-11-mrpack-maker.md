# mrpack maker Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A terminal app that turns a hand-zipped modpack game folder into a Modrinth `.mrpack`. It ships as a Linux (Ubuntu 24.04) executable and a Windows `.exe`.

**Architecture:**
- **One standard-library Python file**, `mrpack-maker/mrpack_maker.py`, with pure functions for:
  - finding the root
  - skipping
  - the tree
  - excluding
  - building the index
- **Thin interactive I/O** around those functions.
- **Modrinth lookup:** one `POST /v2/version_files` call, injectable for tests.
- **Built and released** by the existing release workflow on two runners.

**Tech Stack:** Python 3.12 stdlib (zipfile, hashlib, json, urllib), unittest, PyInstaller, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-11-mrpack-maker-design.md`

## Global Constraints

- **Auto-skip** these paths (case-insensitive, at any depth below the root):
  - folders: `logs/`, `crash-reports/`, `.cache/`, `downloads/`
  - files: `usercache.json`, `usernamecache.json`, `launcher_*`, `.DS_Store`, `Thumbs.db`
- **Tree view:** folders over 20 files show the first 20, then `… N more (type "more <folder>")`.
- **Index format:**
  - `formatVersion 1`, `game "minecraft"`, `dependencies {"minecraft": "1.20.1", "forge": "47.4.29"}` by default
  - file entries `env {"client": "required", "server": "required"}`
- **Modrinth lookup:** `POST https://api.modrinth.com/v2/version_files` with `{"hashes":[sha1...],"algorithm":"sha1"}`, User-Agent `mrpack-maker/<version>`.
- **Output:** `<name>-<version>.mrpack` written next to the input.
- **Release:** `__version__ = "1.0.0"`, tag `mrpack-maker-1.0.0`. Linux build on `ubuntu-24.04`, Windows on `windows-latest`.
- Commits as in the other plans.

## Review Focus

- **A zip with an extra top folder** (`MyPack/mods/...`): the root is found inside it, and the paths in the pack have no `MyPack/` prefix. Tested by `test_find_root_nested`.
- **Mixed slashes or case** in typed paths (`Config\jei`, `config/JEI/`): they match. Tested by `test_exclude_normalises`.
- **Modrinth unreachable:** a warning, then every jar goes to overrides and the pack is still written. Tested by `test_offline_all_overrides`.
- **No `mods/` folder anywhere:** a clear error and exit code 1, with no traceback. Tested by `test_no_mods_folder`.
- **Mod Modrinth returns without a primary file flag:** use the first file whose sha1 matches. Tested by `test_lookup_picks_matching_file`.

---

### Task 1: Core functions + tests

**Files:** Create `mrpack-maker/mrpack_maker.py`, `mrpack-maker/test_mrpack_maker.py`.

**Interfaces (produced):**
- `find_root(names: list[str]) -> str`: the prefix ("" or "x/") of the shallowest folder holding `mods/`. Raises `NoModsFolder` if there is none.
- `auto_skipped(rel: str) -> bool`
- `tree_lines(rels: list[str], expand: set[str]) -> list[str]`
- `exclude(rels: list[str], typed: str) -> tuple[list[str], int]`: returns the remaining paths and how many were removed (0 means not found).
- `lookup(sha1s: list[str], post=http_post) -> dict[sha1, {"url","sha1","sha512","size"}]`: on any network error it returns `{}` and the caller warns.
- `build_index(name, version, files: list[(rel, bytes)], found: dict) -> (index_dict, overrides: list[(rel, bytes)])`

- [ ] **Step 1: Write the failing tests** (unittest):
  - `test_find_root_flat`
  - `test_find_root_nested`: `["MyPack/mods/a.jar", "MyPack/config/x.toml"]` gives `"MyPack/"`
  - `test_no_mods_folder`: raises `NoModsFolder`
  - `test_auto_skip`: `logs/latest.log`, `crash-reports/c.txt` and `usercache.json` are skipped; `config/x.toml` is not
  - `test_tree_collapses`: 25 files in `config/` give 20 file lines plus a line containing `5 more`; with `expand={"config"}`, all 25 lines
  - `test_exclude_folder`: `config/jei` removes `config/jei/a`, keeps `config/jeiz`
  - `test_exclude_normalises`: `Config\JEI\` removes `config/jei/a`
  - `test_exclude_unknown`: count 0
  - `test_lookup_picks_matching_file`: a fake post returns a version whose files are `[other, match]`; the result holds match's url and sha512
  - `test_offline_all_overrides`: post raises `URLError`; lookup gives `{}`; `build_index` puts every file in overrides and `index["files"] == []`
  - `test_index_shape`: one found jar gives the entry `{"path":"mods/a.jar","hashes":{"sha1","sha512"},"downloads":[url],"fileSize":n,"env":{...}}`, and `dependencies == {"minecraft":"1.20.1","forge":"47.4.29"}`
- [ ] **Step 2:** Run `python3 -m unittest -v` in `mrpack-maker/`. Expected: an ImportError on the missing names.
- [ ] **Step 3:** Implement the functions. Paths are POSIX, relative to the root; matching is lower-case.
- [ ] **Step 4:** Run the tests. Expected: 11 OK.
- [ ] **Step 5:** Commit "mrpack maker: core".

### Task 2: Interactive flow + local smoke test

**Files:** Modify `mrpack-maker/mrpack_maker.py`. Add `main(argv)`:
- **Arguments:** `[input] [--yes]`. `--yes` skips every prompt, using no exclusions and the defaults.
- **Input:** a zip or a folder. When none is given, it asks for the path.
- **Flow:** print the skipped list and the tree, then the exclusion loop with `more <folder>`, then name (default: the input's stem), version (default 1.0.0), and Y/N.
- **Output:** write the mrpack and print the summary: N downloaded from Modrinth, bundled mod names, output path.
- **Enter at the end:** when double-clicked, wait for Enter. Copy the updater's `GetConsoleProcessList` check on Windows; never wait on Linux.

- [ ] **Step 1:** Make a test zip in the scratchpad: `Pack/mods/` with one real Modrinth jar (curios from the Gradle cache) and one own jar, plus `Pack/config/a.toml` and `Pack/logs/latest.log`.
- [ ] **Step 2:** Run it, piping `config/a.toml`, a blank line, the defaults and `y`. Expected:
  - the tree shows `mods/` and `config/`, and no `logs/`
  - the output `Pack-1.0.0.mrpack` holds `modrinth.index.json` with the curios entry, `overrides/mods/<own>.jar`, and no `overrides/config/a.toml`
- [ ] **Step 3:** Build locally with PyInstaller and run the binary with `--yes` on the same zip. Expected: the same pack contents.
- [ ] **Step 4:** Commit "mrpack maker: interactive flow".

### Task 3: Release

**Files:** Modify `.github/workflows/release.yml`:
- the `mrpack-maker` folder case: Windows build in the existing job, as for the updater
- a Linux job on `ubuntu-24.04` that runs when the tag starts with `mrpack-maker-`, builds, smoke tests with `--yes`, and uploads `mrpack_maker`

Create `release-notes/mrpack-maker-1.0.0.md` and a README section.

- [ ] **Step 1:** Push. Wait for the run. The release has `mrpack_maker.exe`, `mrpack_maker` and `mrpack_maker.py`.
- [ ] **Step 2:** curl the Linux asset, `chmod +x` it, and run it with `--yes` on the test zip. The pack is correct.
- [ ] **Step 3:** Add a download page card with the Linux and Windows zips.
