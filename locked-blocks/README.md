# Locked Blocks (Forge 1.20.1)

Players can't break or place blocks, except the ones you allow with two block tags. Made for dungeon packs: the walls stay put, but ores can still be mined.

## Exceptions

| Tag | Blocks in it can be |
|---|---|
| `lockedblocks:breakable` | broken. By default: every ore (`#forge:ores`). |
| `lockedblocks:placeable` | placed. Empty by default. |

Add blocks with a datapack, e.g. `data/lockedblocks/tags/blocks/placeable.json`:

```json
{
  "replace": false,
  "values": ["minecraft:torch", "minecraft:wall_torch", "#minecraft:beds"]
}
```

- Torches need both `torch` and `wall_torch`: the wall version is a separate block.
- A block that's placeable but not breakable can't be picked up again. Put it in both tags if players should be able to remove it.
- `/reload` picks up tag changes.

## What's covered

- **Breaking**: blocks don't even crack, and anything that breaks blocks in one hit is stopped too. No messages are shown for breaking or placing. Stripping logs, tilling, making paths and scraping copper count as breaking.
- **Placing**: blocks, buckets of water and lava, and fire from flint and steel or fire charges. Lighting campfires and candles still works.
- **Explosions** only destroy breakable blocks.
- **Fire** can burn on locked blocks but never burns them away.
- **Mobs**: endermen, withers, ravagers and the like can't break or place locked blocks, and farmland can't be trampled.
- **Creative** players can break and place anything.

Opening chests, doors, buttons and levers is not affected.

## Config

`serverconfig/lockedblocks-server.toml` inside the world folder:

| Option | Default | |
|---|---|---|
| `enabled` | `true` | Turns the mod on or off. |
| `dimensions` | `[]` | Where blocks are locked, e.g. `["endlessgeneration:dungeon"]`. Empty = every dimension. |
| `creativeBypass` | `true` | Creative players ignore the rules. |
| `protectFromExplosions` | `true` | Explosions only break breakable blocks. |
| `protectFromMobs` | `true` | Mobs can't change locked blocks; no farmland trampling. |
| `protectFromFire` | `true` | Fire never burns locked blocks away. |

To ship a config with a world, put the file in the template world's `serverconfig` folder.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`.
