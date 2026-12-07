# Optional Template World (Forge 1.20.1)

Adds a **"Template World"** world type. Creating a world with it unzips a
pre-made world from your modpack and opens it, so every new world (e.g. a
skyblock island) starts out exactly the same.

No other mods are required.

## For modpack makers

1. Build your template world in singleplayer, using the same modpack, on 1.20.1.
2. Zip the world folder (the one containing `level.dat`). Either layout works:
   - `level.dat`, `region/`, ... at the zip root, or
   - a single folder inside the zip (`MySkyblock/level.dat`, ...).
3. Put the zip in `<instance>/worldtemplates/`. The folder is created on first
   launch if it is missing.
4. Optional: edit `config/optionaltemplateworld-client.toml`:

| Option | Default | What it does |
|---|---|---|
| `templateFolder` | `"worldtemplates"` | Folder holding the zips (relative to the instance, or absolute). |
| `defaultTemplate` | `""` | Template used when the player doesn't pick one. Empty = first alphabetically. |
| `makeDefaultWorldType` | `false` | Pre-select "Template World" on the Create World screen. Turn this on for skyblock packs. |
| `applyCreateScreenSettings` | `true` | Game mode, difficulty, hardcore and cheats from the Create World screen overwrite the template's (the saved player's game mode too). Set to `false` to keep the template's values. |

## For players

Create New World → **World** tab → World Type: **Template World** →
**Customize** to pick a template → **Create New World**.

The world name, game mode, difficulty and Allow Commands you pick are used.
Everything else (seed, terrain, game rules, player position, inventory) comes
from the template, so the seed, structure and bonus chest options are greyed
out while Template World is selected.

### Saving a template: the player is copied too

In singleplayer, the world owner's player is loaded from `level.dat`, not
from `playerdata/<uuid>.dat` (that file is written too, but the copy in
`level.dat` wins). Whoever opens a copied world gets the template's saved
player: position, inventory, XP and health. Before you save and zip the
template, stand at the spawn point with the starting inventory you want.

## Notes

- Don't install this together with Forced Template World: that mod takes over
  the Create New World button, so this world type can't be reached.
- This mod only works client-side (singleplayer / LAN). On a dedicated server,
  copy the unzipped world into the server folder as `world/` yourself.
- Templates saved in an older Minecraft version trigger the vanilla
  "back up this world?" prompt, so save templates in 1.20.1.
- `session.lock`, `uid.dat` and `level.dat_old` from the template are not copied.
- Templates of any size work. The copy runs in the background with a progress
  bar and a Cancel button; cancelling deletes the half-copied world. Each new
  world is a full copy, so it uses as much disk space as the unzipped template.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/optionaltemplateworld-1.0.0.jar`.
