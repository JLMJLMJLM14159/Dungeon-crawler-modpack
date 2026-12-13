# Deep Pockets 1.4.0

- **Safe stays Safe.** An item from Safe that you drop, throw (a trident, a thrown weapon) or shoot is still Safe when
  you or a party member picks it up again. If you die, give up, or go down a floor while it's lying in the dungeon, it comes back to your Safe. Things
  you mine during a run are Safe too.
- **Strongbox**: a new block for the dungeon's rest rooms. Click it during a run and everyone in your party gets their
  Temporary moved into Safe (a party member who's offline gets it when they come back). Then the strongbox is gone.
- **Always sorted**: Safe and Temporary are sorted by kind (weapons, armour, tools, ammo, food, potions, charms,
  materials, blocks, other), then A to Z, most worn first.
- **Reward chests**: loot from chests in the new `safeLootTables` config list (by default the example dungeon's
  challenge chest) goes straight into Safe, whether you take it out by hand, shift-click it or Quick Loot the chest.

Needs Endless Generation 1.16.0 or newer for the strongbox. Forge 1.20.1.
