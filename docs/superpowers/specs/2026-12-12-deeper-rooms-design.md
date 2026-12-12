# Deeper floors get new rooms; lower boss ceiling; spiders and creepers

## Why
Going down should feel like progress: new places appear on deeper floors. The wither is out of reach in the
14-tall arena. Players need string for bows (spiders) and the dungeon wants a bit more danger (creepers).

## Decided (with the user)
- **Endless Generation 1.7.0**: a room whose file name has an `f<N>` part (e.g. `room_f3_forge.nbt`) is only picked
  from floor N on. Rooms without one appear on every floor. Early rooms keep appearing deeper down (rooms add up).
- **Example dungeon 1.0.12**, 8 new rooms: library, barracks (floor 1); flooded cistern, spider-web corridor
  (floor 2); lava forge, prison cells (floor 3); sculk hall, obsidian vault (floor 4).
- **Boss arena 8 tall** (6 blocks of air inside), pillars cut to match, so the wither stays in sword reach.
- **Spiders** turn up around the ordinary dungeon (corridors and rooms) so players get string; the spider-web
  corridor has several (cave spiders too).
- **Creepers** turn up too. Locked Blocks already limits explosions to breakable blocks (`protectFromExplosions`),
  and the wither's block breaking (`protectFromMobs`), so no new code is needed for that.

## Approaches
1. Floor in the file name (picked): no new files, works for structure-block users, matches how types already work.
2. A sidecar JSON per room: more flexible (max floor, weights) but more files to keep in sync. Not needed yet.
3. Datapack tags listing rooms per floor: hard to read for someone adding one room.

## Builder's calls
- "Spawn naturally" = mobs saved in rooms with a chance (Endless Generation's way), since the dungeon has no
  natural spawning; they appear as rooms are built while you explore.
- The mod's own placeholder `boss_arena` is lowered too, and its README advice updated.
- Mob chances, room layouts, loot: builder's choice, in the style of the existing rooms.
