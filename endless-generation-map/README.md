# Endless Generation Map (Forge 1.20.1)

An add-on for **Endless Generation**: a map of your dungeon run, drawn chunk by chunk. Requires Endless Generation 1.9.0 or newer on both the client and the server; Forge won't start without it.

## Using it

- **Press M** in the dungeon to open the map. One square is one 16×16 cell (a chunk).
- **Rooms you've been in** are coloured by type: start, corridor, room, loot, rest, boss, and purple for the exit room with the way down.
- **Grey rooms** are ones behind an open door that you haven't entered yet.
- **Open doorways** are the light gaps between rooms. Bricked-up doorways aren't shown.
- **The white arrow** is you, pointing the way you face.
- **Party members** each get their own coloured arrow with their name above it, on both the map and the minimap. If one is off the edge of the minimap, their arrow waits at the edge, on the side they are. Everyone in a party shares one map, so rooms any of you explore show up for all of you.
- **Controls:** drag to move around, scroll to zoom. **Centre** jumps back to you, and M or Esc closes it.
- **A minimap** sits in the top-right corner with the floor you are on and your depth (it moves down below any potion effect icons). Turn it off with the **Minimap** button on the map screen, or `showMinimap` in `config/endlessgenerationmap-client.toml`. In the same file, `minimapSize` sets its size, `minimapCorner` the corner (`TOP_LEFT`, `TOP_RIGHT`, `BOTTOM_LEFT` or `BOTTOM_RIGHT`) and `minimapOffsetX` / `minimapOffsetY` move it further in from the edges.
- The key can be changed in Controls, under "Endless Generation".
- The map belongs to the run: it's kept when you leave and rejoin, and starts empty on a new run. You only see rooms you or your party have found.

## Building

```bash
./gradlew build
```

Endless Generation's jar is in `libs/maven/`. To build against a newer version, put its jar there under the new version number and update `build.gradle`.
