# Exact Spawn (Forge 1.20.1)

Players without a bed always appear **exactly** at the world spawn point.

In vanilla, a new player (or one respawning without a bed or respawn anchor) is put at a random spot within
`spawnRadius` blocks of the world spawn, on the **highest block** of that column. So a roof over the spawn,
even one made of barriers, means players appear on top of it. With this mod they appear at the exact spawn
block (as set with `/setworldspawn`, including its Y and angle), facing the spawn angle. They are only moved
up if that spot is inside blocks.

- No config, no new blocks or items. `spawnRadius` is ignored.
- Needed on the server (or in singleplayer). Clients don't need it.
- Beds, respawn anchors and `/spawnpoint` work as in vanilla.
- Make sure the spawn block has room for a player (2 blocks of air), or they'll be moved up until there is.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`.
