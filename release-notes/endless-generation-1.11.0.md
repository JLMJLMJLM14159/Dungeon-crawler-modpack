# Endless Generation 1.11.0

- **Exit room after the boss**: when the boss dies, a wall of the boss room opens into a new room with the way down
  (crying obsidian) in it, built on the side opposite where you came in when there's space. Because it only appears
  after the fight, you can't already be standing on the way down when it opens. Room packs add these as `exit_` rooms;
  give the boss room a second doorway for it to open from. Without either, the way down appears in the boss room as
  before.
- **Better loot deeper down**: players in a run get +1 Luck per floor after the first (`lootLuckPerFloor`, 0 turns it
  off). Loot table entries with a `quality` come up more often the deeper you are. The Luck is removed when you leave.

Forge 1.20.1.
