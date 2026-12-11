# Dungeon Theme + Linux updater Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A client-only Forge 1.20.1 mod that recolours every menu to the Workbench Steps theme. Then a Linux build of the mod updater.

**Architecture:**
- **Swap only while a screen draws.** A flag is set around `Screen.renderWithTooltip`. While it's set, a mixin on `GuiGraphics.innerBlit` swaps each texture for a recoloured copy (made once, cached, cleared on reload). A mixin on the two float `drawString` overloads swaps vanilla label greys for light text.
- **Pure colour rules, tested without Minecraft.** The colour rules are pure functions in `Palette`, unit-tested with no Minecraft classes.
- **Linux updater.** The updater gets a second release job on `ubuntu-24.04`.

**Tech Stack:** Forge 1.20.1-47.4.29, ModDevGradle legacyforge 2.0.149, Java 17, Mixin 0.8.5, JUnit 5; PyInstaller on GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-11-dungeon-theme-design.md`

## Global Constraints

- **Client-only.** Use `displayTest="IGNORE_ALL_VERSION"`; servers don't need it.
- **Colours** are copied from Workbench Steps `Theme`:
  - BG 0xFF141317
  - PANEL 0xFF23212A
  - BORDER 0xFF3A3642
  - ROW 0xFF2C2933
  - ACCENT 0xFFE0A040
  - TEXT 0xFFE8E4DC
- **Not themed:** the HUD; book screens (view, edit, lectern); sign editing; `textures/gui/title/`; map backgrounds; the panorama; tooltips.
- **Config:** `config/dungeontheme-client.toml` holds:
  - `enabled` (default true)
  - `skipTextures` (list of `namespace:path`, default empty)
  - `skipScreens` (list of class names, default empty)
- **Repo layout:**
  - project `/home/user/dungeon-theme-1.20.1`, copied to the modpack folder `dungeon-theme/`
  - mod id `dungeontheme`, version 1.0.0, tag `dungeon-theme-1.0.0`
- **Commits:** author JLMJLMJLM14159 <JLMJLMJLM14159@users.noreply.github.com>, with the session's Co-Authored-By / Claude-Session lines.
- **Linux updater:**
  - version 1.1.1, built on `ubuntu-24.04`
  - asset name `update_custom_mods` (no extension)
  - smoke test: `--check` prints "Mods folder:"

## Review Focus

- **Dark text on dark panels** in screens that draw labels in a dark colour other than 0x404040 (e.g. 0x3F3F3F, 0x000000 without shadow). Expect light text. Task 1 tests `Palette.text`.
- **Coloured pixels shifted.** Furnace flame, brewing bubbles, XP-green enchant text and item icons must keep their colours. Task 1 tests that saturated colours and alpha are untouched.
- **HUD textures themed by mistake** while a screen is open (hotbar behind the inventory, Mana Bar). Expect them unchanged. Task 2's in-game check opens the inventory and compares the hotbar.
- **Resource reload (F3+T)** leaving stale or freed themed textures. Expect the menus to re-theme correctly. Task 2's in-game check presses F3+T.
- **A texture that can't be read** (dynamic or atlas). Expect it drawn as-is with no crash or log spam. Task 2 caches "not themeable" and logs once.

---

### Task 1: Scaffold + colour rules

**Files:**
- Create the project `/home/user/dungeon-theme-1.20.1`, copying the build setup from `/home/user/exact-spawn-1.20.1` (mixin block, `MixinConfigs`, mixin annotation processor).
  - Add JUnit as in Workbench Steps: test classpath += main; `useJUnitPlatform`.
  - `.gitignore`: build/, .gradle/, run/, logs/
- Create: `src/main/java/com/dungeontheme/DungeonTheme.java`, `Config.java`, `client/Palette.java`
- Create: `src/main/resources/dungeontheme.mixins.json` (package `com.dungeontheme.mixin`, client mixins), `pack.mcmeta`
- Test: `src/test/java/com/dungeontheme/client/PaletteTest.java`

**Interfaces:**
- Produces:
  - `Palette.pixel(int argb) -> int argb`: the recolour for general textures.
  - `Palette.hoverPixel(int argb) -> int argb`: the amber ramp for the hovered-button rows of `minecraft:textures/gui/widgets.png`.
  - `Palette.text(int rgb, boolean shadow) -> int rgb`
  - `Config.enabled()`, `Config.skipTexture(ResourceLocation)`, `Config.skipScreen(Screen)`
- Inputs and outputs are ARGB ints (alpha in the top byte). Note that NativeImage stores ABGR, so conversion is Task 2's job.

- [ ] **Step 1: Write the failing tests in `PaletteTest`:**
  - `panelGreyBecomesPanel`: `pixel(0xFFC6C6C6) == 0xFF23212A`
  - `whiteBevelBecomesBorder`: `pixel(0xFFFFFFFF) == 0xFF3A3642`
  - `rampKeepsOrder`: for grey levels g1<g2 in 0..255, the luminance of `pixel(g1)` is ≤ that of `pixel(g2)`
  - `slotDarkerThanPanel`: the luminance of `pixel(0xFF8B8B8B)` is < that of `pixel(0xFFC6C6C6)`
  - `colouredPixelKept`: `pixel(0xFFFF8000) == 0xFFFF8000`, `pixel(0xFF3FA9F5) == 0xFF3FA9F5`
  - `alphaKept`: `pixel(0x80C6C6C6) >>> 24 == 0x80`, and `pixel(0x00000000) == 0x00000000`
  - `hoverIsAmber`: `hoverPixel(0xFFA0A0A0)` has red > blue by at least 0x30
  - `labelGreyBecomesText`: `text(0x404040,false) == 0xE8E4DC`, `text(0x3F3F3F,false) == 0xE8E4DC`, `text(0x000000,false) == 0xE8E4DC`
  - `otherTextKept`: `text(0xFFFFFF,true) == 0xFFFFFF`, `text(0xFF5555,false) == 0xFF5555`, `text(0x404040,true) == 0x404040`
- [ ] **Step 2:** Run `./gradlew test`. Expected: compile failure (Palette is missing).
- [ ] **Step 3: Implement `Palette`.**
  - Grey test: saturation (max−min)/max < 0.18, or max < 24.
  - Grey pixels map luminance through a piecewise-linear ramp with these points:
    - 0→#0A090C
    - 0x37→#141317
    - 0x55→#18171C
    - 0x8B→#1B1A20
    - 0xC6→#23212A
    - 0xFF→#3A3642
  - The hover ramp uses the same breakpoints, ending at #8A6428 / 0xC6→#5A4220.
  - `text` maps only no-shadow colours with max channel ≤ 0x40 and low saturation.
- [ ] **Step 4: Write the remaining files.**
  - `Config`: a ForgeConfigSpec CLIENT spec with the three keys. When the spec isn't loaded, `enabled()` returns true.
  - `DungeonTheme`: on CLIENT only, registers the config.
  - `mods.toml`: depends on forge and minecraft.
- [ ] **Step 5:** Run `./gradlew test build`. Expected: PaletteTest 9/9 and BUILD SUCCESSFUL.
- [ ] **Step 6:** `git init`, then commit "Dungeon Theme: scaffold and colour rules".

### Task 2: Themed textures while screens draw

**Files:**
- Create: `client/ThemedTextures.java`
- Create: `mixin/ScreenMixin.java` (`Screen.renderWithTooltip` HEAD/TAIL)
- Create: `mixin/GuiGraphicsMixin.java` (`@ModifyVariable` on the ResourceLocation argument at HEAD of both `innerBlit` overloads)
- Modify: `DungeonTheme.java` (reload listener)

**Interfaces:**
- Consumes: `Palette.pixel`, `Palette.hoverPixel`, `Config.*`
- Produces:
  - `ThemedTextures.drawingScreen` (static boolean, true only inside `renderWithTooltip`, and false when the screen is skipped or disabled)
  - `ThemedTextures.swap(ResourceLocation) -> ResourceLocation`
  - `ThemedTextures.clear()`

- [ ] **Step 1: Implement `ThemedTextures.swap`.**
  - Return the original when any of these hold:
    - not drawing a screen
    - the texture is skipped: config `skipTextures`, any path under `textures/gui/title/`, `textures/map/`
    - the namespace is `dungeontheme`
  - Otherwise return a cached `dungeontheme:themed/<ns>/<path>`. On first use:
    - Read the resource with `NativeImage.read`.
    - Recolour every pixel, converting ABGR to ARGB and back. For `minecraft:textures/gui/widgets.png`, use `hoverPixel` on rows 86–105, the hovered button.
    - Register it with `TextureManager.register(new DynamicTexture(image))`.
  - Failures cache the original and log once at WARN with the texture name.
- [ ] **Step 2: Implement the screen flag in `ScreenMixin`.**
  - At HEAD, set `drawingScreen = Config.enabled() && !skipped(this)`.
  - At TAIL, set it to false.
  - Skipped screens: `BookViewScreen`, `BookEditScreen`, `LecternScreen`, `AbstractSignEditScreen`, plus config `skipScreens`.
- [ ] **Step 3: Register a reload listener** (`RegisterClientReloadListenersEvent`) that calls `clear()`. `clear()` releases each themed texture from the TextureManager and empties the cache.
- [ ] **Step 4:** Build, add `modRuntimeOnly` to a test env as Workbench Steps did (the test world, with Curios), and run the client.
- [ ] **Step 5: Check in game, with a screenshot of each:**
  - title screen and options
  - inventory, with the hotbar HUD still vanilla below it
  - chest, furnace (flame still orange), crafting table, anvil, enchanting table, creative inventory
  - press F3+T and reopen the inventory: still themed, no errors in the log

  Expected: panels, slots and buttons dark; coloured icons unchanged; the hotbar unchanged.
- [ ] **Step 6:** Commit "Themed textures while screens draw".

### Task 3: Text, backgrounds, tuning

**Files:**
- Create: `mixin/GuiGraphicsTextMixin.java`. This is `@ModifyVariable` on the colour argument of `drawString(Font,String,float,float,int,boolean)` and `drawString(Font,FormattedCharSequence,float,float,int,boolean)`. It applies `Palette.text` when `drawingScreen` is set; the int and Component overloads delegate to these two.
- Create: `mixin/ScreenBackgroundMixin.java`. It cancels `Screen.renderDirtBackground` at HEAD when `drawingScreen` is set, and fills the screen with BG instead.
- Modify: `Palette.java` ramp points only, if the screenshots show they need tuning. Keep the tests' fixed points.

- [ ] **Step 1:** Implement both mixins, build, run.
- [ ] **Step 2: Screenshots:**
  - inventory titles readable ("Crafting", "Inventory")
  - chest title readable
  - options and world select on the dark background
  - a Curios screen
  - a book still paper-coloured
- [ ] **Step 3:** Tune and hand-fix anything off, recording each change as a ruling. Run `./gradlew test`: PaletteTest is still 9/9.
- [ ] **Step 4:** Commit "Readable text and dark backgrounds".

### Task 4: Release Dungeon Theme

- [ ] **Step 1:** Write the README: what is themed, what isn't, the config keys, client-only. Commit.
- [ ] **Step 2:** Copy the project with `git archive` to the modpack's `dungeon-theme/` and check that `./gradlew build` there succeeds.
- [ ] **Step 3:** Add `release-notes/dungeon-theme-1.0.0.md` and a README table row. Commit and push to main.
- [ ] **Step 4:** Wait for the workflow run. Check the `dungeon-theme-1.0.0` release has `dungeontheme-1.20.1-1.0.0.jar`, then curl it and check its contents.
- [ ] **Step 5:** Zip the jar with the README, upload the asset, and add a download-page card. Update the local page copy as well.

### Task 5: Linux updater

**Files:**
- Modify: `updater/update_custom_mods.py` (`__version__ = "1.1.1"` only)
- Modify: `.github/workflows/release.yml`. Add a job `updater-linux`:
  - runs on `ubuntu-24.04`
  - `needs` the main job
  - only when the tag starts with `updater-`
  - Python 3.12
  - PyInstaller `--onefile --console --name update_custom_mods`
  - smoke test in `$RUNNER_TEMP/pack` with `--check`, grepping "Mods folder:"
  - `gh release upload "$TAG" dist/update_custom_mods`
- Modify: `README.md` (updater section: Linux download, `chmod +x update_custom_mods`, run `./update_custom_mods`)
- Create: `release-notes/updater-1.1.1.md`

- [ ] **Step 1:** Run the existing smoke test locally on Linux: build with PyInstaller in the scratchpad, then run `--check` in a fake pack. Expected: "Mods folder: <fake>/mods" and exit 0, with no Enter prompt.
- [ ] **Step 2:** Make the edits above, commit and push.
- [ ] **Step 3:** Wait for the run. The release `updater-1.1.1` must have `update_custom_mods.exe`, `update_custom_mods.py` and `update_custom_mods`. Download the Linux asset with curl, `chmod +x` it, and run `--check` in a fake pack: it prints "Mods folder:".
- [ ] **Step 4:** Add the Linux download to the download page's updater card (upload the asset, then edit).
