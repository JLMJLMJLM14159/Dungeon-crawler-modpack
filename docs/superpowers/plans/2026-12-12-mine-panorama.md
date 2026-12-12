# Mine Panorama Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Six title-screen panorama pictures taken inside the mine (with a zombie miner and a skeleton looking at the camera), shipped in the example dungeon's KubeJS files.

**Architecture:** A throwaway Python script builds one test structure (corridor + mine + corridor, ores rolled with the processor list's weights, jigsaws replaced by their final state, no mobs, closed by a deepslate shell). It is placed in the test world with `/place template`, and a throwaway KubeJS client script calls `Minecraft.grabPanoramixScreenshot(gameDirectory, 1024, 1024)`. The six PNGs go into `example-dungeon/kubejs/assets/minecraft/textures/gui/title/background/`.

**Tech Stack:** Python 3 + nbtlib (scratch only), KubeJS 2001.6.5 in the test client, Forge 1.20.1.

**Spec:** docs/superpowers/specs/2026-12-12-mine-panorama-design.md

## Global Constraints

- Six files `panorama_0.png` … `panorama_5.png`, each 1024×1024.
- No code changes to any mod; capture scripts stay in the scratchpad, not the repo.
- Released as example-dungeon 1.0.10 (`release-notes/example-dungeon-1.0.10.md`), download page card updated.

## Review Focus

- Void, sky or jigsaw blocks visible through the mine's east/west doorways → covered by Task 1 Step 3 (look both ways).
- Hand, crosshair, block outline or chat in the pictures → Task 2 Step 3 (inspect all six).
- Seams between faces (wrong FOV or rotation) → Task 3 Step 2 (title screen turning, two screenshots apart in time).
- KubeJS assets not yet loaded when the title screen first shows → Task 3 Step 2 uses a fresh client start.
- Dungeon Theme recolouring the panorama → it skips `textures/gui/title/`; Task 3 Step 2 runs with Dungeon Theme installed.

---

### Task 1: Mine scene in the test world

**Files:** Create (scratch): `scratchpad/pano/make_scene.py`, output `scratchpad/wltm/run/kubejs/data/panorama/structures/mine_scene.nbt`

- [ ] **Step 1:** `make_scene.py` reads `room_mine.nbt` and `corridor_straight.nbt` (nbtlib). Layout along x: corridor (transposed x↔z, so it runs east-west) at x 0–15, mine at 16–31, corridor at 32–47; every non-set position inside 48×7×16 is explicit air; a deepslate_bricks shell one block outside that box. Purple wool → weighted pick from the processor list weights (fixed seed 7); jigsaw → its `final_state`; `entities` empty.
- [ ] **Step 2:** In game (Dungeon Base test world): `/place template panorama:mine_scene 1000 100 0`.
- [ ] **Step 2b (user asked 2026-12-12):** two frozen mobs facing the camera at (1021.5, 101, 7.5), eye height: a zombie with an iron pickaxe ~4 blocks east, just south of the rail; a skeleton with a bow further east on the north side. `/summon` with `NoAI:1b,PersistenceRequired:1b,Silent:1b`, `Rotation` aimed at the camera, `HandItems` set; check their heads face the camera too.
- [ ] **Step 3:** `/tp @s 1021.5 101 7.5 90 0` and `… -90 0`: screenshot both directions. Expected: ore walls, beams, lanterns, corridor and deepslate beyond each doorway; no purple wool, no jigsaw, no sky; both mobs looking at the camera.

### Task 2: Capture

**Files:** Create (scratch): `scratchpad/wltm/run/kubejs/client_scripts/panorama.js`

- [ ] **Step 1:** Client script: on right-clicking air with a blaze rod (client side), call `Client.grabPanoramixScreenshot(Client.gameDirectory, 1024, 1024)` once.
- [ ] **Step 2:** `/tp @s 1021.5 101 7.5 -90 0` (facing east down the mine, between the first two supports), hide the HUD (F1), give a blaze rod, right-click.
- [ ] **Step 3:** Expected: `run/screenshots/panorama_0..5.png`, 1024×1024 each; look at all six: no hand, outline, HUD or chat.

### Task 3: Ship it

**Files:** Create: `example-dungeon/kubejs/assets/minecraft/textures/gui/title/background/panorama_{0..5}.png`; Modify: `example-dungeon/README.md`; Create: `release-notes/example-dungeon-1.0.10.md`

- [ ] **Step 1:** Copy the six PNGs into the repo and into the test client's `run/kubejs/assets/...`; remove the capture script and the scene from the test client.
- [ ] **Step 2:** Fresh client start: screenshot the title screen, and again 20 s later. Expected: the mine, turning; no seams; logo, splash and dark buttons unchanged.
- [ ] **Step 3:** README: a line under the KubeJS section (title-screen background, where the files are, delete them for vanilla's). Release notes. Commit, push, check the release's `example-dungeon-kubejs.zip` contains the six files, update the download page card.
