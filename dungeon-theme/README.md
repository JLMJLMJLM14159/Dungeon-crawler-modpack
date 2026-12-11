# Dungeon Theme (Forge 1.20.1)

Gives every menu in the game the dark dungeon look: inventories, chests, furnaces, crafting tables,
anvils, enchanting tables, the creative inventory, the title screen, options, world select, pause
menu, and menus added by other mods (Curios, benches, ...).

- Grey panels, slots and buttons become dark; hovered buttons turn amber.
- Anything coloured stays as it is: item icons, the furnace flame, arrows, XP numbers, mod artwork.
- Dark labels ("Inventory", "Crafting", ...) become light so they can be read on the dark panels.
- The dirt behind menus and lists becomes plain dark.
- The HUD (hotbar, hearts, chat) is never changed, even while a menu is open.
- Books, lecterns, signs and guide books (Patchouli) keep their paper and wood.

Client-only. It doesn't change any files: textures are recoloured in memory while a menu is drawn,
so it works with resource packs and is redone after F3+T.

## Settings

`config/dungeontheme-client.toml`:

| Setting | Default | What it does |
|---|---|---|
| `enabled` | `true` | `false` gives you the normal grey menus back. |
| `skipTextures` | `[]` | Textures to leave alone, e.g. `["somemod:textures/gui/bench.png"]`. |
| `skipScreens` | `["vazkii.patchouli.*"]` | Screens to leave alone, by class name (full or simple), or a whole package ending in `.*`. |

If a mod's menu looks wrong (for example dark text on a dark background), add its screen or its
texture to the skip lists.

## How it works

While a screen draws (`Screen.renderWithTooltip`), every texture it blits through `GuiGraphics` is
swapped for a recoloured copy made the first time it is used. Only grey pixels are recoloured
(by brightness, onto a dark ramp, so bevels keep their shape), plus vanilla's tan "paper" panels.
Text drawn in a near-black grey is drawn light instead. Sprite atlases, entity textures, the title
logo, maps and skins are never touched.

## Building

```bash
./gradlew build
```

The jar is in `build/libs/`. `./gradlew test` runs the colour-rule tests.
