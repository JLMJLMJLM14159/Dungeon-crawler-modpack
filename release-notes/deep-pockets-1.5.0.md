# Deep Pockets 1.5.0

- **New block: the lockbox** (`deeppockets:lockbox`), for dungeon builders. What it touches is Safe during a run:
  - a chest or barrel touching a lockbox gives Safe loot (also with Quick Loot);
  - a block touching a lockbox drops Safe items when you mine it.
- It replaces the automatic rules: the `safeLootTables` config is gone, and mined blocks are no longer Safe unless a
  lockbox touches them. Everything else you find or mine in a run is Temporary.
- The lockbox can't be broken and does nothing on its own. The strongbox is unchanged.

Forge 1.20.1. Use with example dungeon 1.0.28 or newer, which places lockboxes by the challenge chest and behind the
mine's ores.
