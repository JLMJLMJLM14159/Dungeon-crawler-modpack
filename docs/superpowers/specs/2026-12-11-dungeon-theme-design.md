# Dungeon Theme + Linux updater: design

Two pieces of work, in this order:

1. **Dungeon Theme**, a new client-only Forge 1.20.1 mod that gives every menu in the game the Workbench Steps look.
2. **A Linux build of the mod updater**, alongside the Windows exe.

Approved by the user on 2026-12-11.

## 1. Dungeon Theme

### Why

The pack's Workbench Steps screen is dark (charcoal panels, darker slots, amber accents, light text), and every other screen is
still vanilla grey. The user wants the whole game to feel like one dungeon-themed game.

### Goals

- **Every menu in the game:**
  - title screen, pause menu, options, world select / create
  - multiplayer, mods list, the player inventory, creative inventory
  - chests, furnaces, crafting table, anvil, enchanting table, brewing stand, the other vanilla workstations
  - modded menus (Curios, Lootr chests, Truly Modular's own screen, ...)
- **Buttons, sliders, text fields and tabs** use the theme everywhere.
- **Readable text:** the dark-grey menu titles ("Chest", "Inventory", ...) become light.
- Off switch in the config.

### Non-goals

- **The in-game HUD:** hotbar, hearts, hunger, XP bar, the Mana Bar, chat, boss bars. "Every menu" means screens you open, not the HUD.
- **Hand-redrawing each screen's layout** (that's what Workbench Steps does; this mod only changes colours).
- **The Workbench Steps screen**, which is already themed.

### Anti-goals (fail even if it "works")

- Text you can't read: dark text left on a dark panel anywhere.
- Icons, items, arrows, flames, bubbles etc. losing their colours.
- Book and sign screens turned dark: they are paper and wood, so they are left as they are (builder's call, see below).
- Anything changing on the server or in gameplay.

### Approaches considered

1. **Recolour menu textures as they're drawn (picked by the user).** While a screen is being drawn, every texture it
   draws is swapped for a recoloured copy made on first use. Greys go to the theme colours; coloured pixels are kept.
   This covers vanilla and modded menus without per-menu work. The catch: colours are matched by rule, so an unusual
   modded menu can look a bit off. Those get hand fixes.
2. **Hand-drawn textures for vanilla menus.** Pixel-perfect vanilla, but modded menus stay grey, and it's a lot of drawing.
3. **Redraw every screen in code** like Workbench Steps. Far too big.

### How it works (approach 1)

- **When a texture gets swapped.** A flag is on only while the current `Screen` renders: from `GameRenderer`'s call to
  render the screen, until it returns. While it's on, every texture a `GuiGraphics` blit draws is swapped for its themed
  copy. That includes nine-sliced blits, and so buttons. Swapping only during screen rendering is what leaves the HUD
  alone, even when the HUD and a screen draw in the same frame, and even for HUD textures that live under
  `textures/gui/`.
- **Making the themed copy.**
  - It's made the first time a texture is drawn in a screen: load the original image from the resource manager, recolour
    it, and register it as a dynamic texture under the mod's own namespace.
  - It's cached, and the cache is cleared on resource reload (F3+T, resource pack changes).
  - Textures that can't be loaded as an image (atlases, dynamic textures) are drawn as they are.
- **The colour rule.**
  - **Low-saturation pixels** (greys) are recoloured by brightness, along a ramp through the Workbench Steps colours.
    The ramp only ever goes up as brightness goes up, so bevels, slot edges and the furnace's empty arrow keep their
    light/dark shape. Vanilla's light panel grey (#C6C6C6) lands on the panel colour #23212A, slot grey (#8B8B8B) lands
    darker than that, and white bevel highlights land on the border colour #3A3642.
  - **Coloured pixels and transparency** are kept as they are.
  - **The hovered button** in `widgets.png` gets an amber ramp instead of vanilla's blue, to match the amber accents.
- **Text.**
  - While a screen renders, `GuiGraphics` text drawn in vanilla's label greys is drawn in the theme's light text colour
    instead: 0x404040 is the one every container title uses, plus near-greys like 0x3F3F3F and black without a shadow.
  - Text in any other colour (white, yellow, red, ...) is left alone.
- **Backgrounds.** The dirt background behind options and world-select screens becomes the theme's background colour.
  The darkened backdrop drawn behind container menus in a world stays.
- **Left alone (skip list):**
  - **Screens:** books (view, edit, lectern) and sign editing.
  - **Textures:** the title logo and edition text (`textures/gui/title/`), map backgrounds.
  - The config adds an extra list of texture paths and screen class names to skip, for any modded menu that looks wrong.
- **Also left as they are (builder's call):** the title screen's moving panorama, item tooltips (the dark purple boxes),
  and anything a mod draws with plain colour fills rather than textures.
- **Config:** `config/dungeontheme-client.toml` holds `enabled` (default true), plus the extra skip lists.
- **Client-only.** Servers don't need it, and players without it see normal menus.

### Constraints

- Forge 1.20.1 (47.4.x), ModDevGradle legacyforge, Java 17, mixins for the hooks. Same build and release setup as the
  pack's other mods: folder `dungeon-theme/`, tag `dungeon-theme-<version>`.
- Uses the same colour constants as Workbench Steps, copied (no dependency between the two mods).
- Must not slow screens down noticeably. Recolouring happens once per texture; after that it's a map lookup per blit.

### Left to the builder

- The exact ramp points and saturation threshold. Tune them against screenshots of:
  - inventory, chest, furnace, crafting table, anvil, enchanting table, creative inventory
  - title, options, world select
  - Curios
- The exact mixin targets in `GuiGraphics` / `GameRenderer` / `Screen`.
- Hand fixes for any screen that looks wrong in those screenshots.

### Done means

- Screenshots of all the screens above, themed.
- Readable titles, HUD unchanged, books and signs unchanged.
- No errors in the log.
- Released through the workflow, with a card on the download page.

## 2. Linux build of the mod updater

### Why

The user wants the auto-update checker as a Linux program too, not just a Windows exe.

### Design

- **New version 1.1.1.** The `updater-<version>` release gets a Linux executable `update_custom_mods` next to the
  Windows `.exe` and the `.py`.
- **Built on Linux.** PyInstaller can't build for another OS, so the Linux binary needs its own job on an Ubuntu 24.04 runner
  (the user runs Linux Mint based on 24.04). It then uploads to the same release.
- **Smoke test** the same way as the exe: in a fake pack folder, `--check` must print "Mods folder:".
- **The script already works on Linux.** When frozen it uses the executable's folder, and it never waits for Enter
  outside Windows. A file manager may need the file marked executable (`chmod +x`); the release notes and README say so.
- README and download page: add the Linux download.
