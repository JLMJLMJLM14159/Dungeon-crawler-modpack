# Endless Generation 1.22.0

- **Difficulty scales with party size, and solo is easier.** Dungeon mobs and bosses have ×0.75 health and deal ×0.75 damage for one player. Each extra player adds +0.35 health and +0.10 damage: 2 players 1.10 / 0.85, 3 players 1.45 / 0.95, 4 players 1.80 / 1.05. This is on top of the per-floor scaling, and arrows and other things a mob causes are scaled too.
- Mobs that only turn up some of the time turn up more often in a party: +25% of their chance per extra player, never above certain.
- Every member counts, downed or dead ones too. Each mob is scaled when it's made, so a player joining or leaving only changes mobs from then on.
- New config settings: `soloHealth`, `soloDamage`, `healthPerExtraPlayer`, `damagePerExtraPlayer`, `mobChancePerExtraPlayer`.
- Minecraft caps health at 1024: a mob meant to have more (a big party's boss on a deep floor) takes less damage from each hit instead, so it stays as tough as it should be.
- Mobs made by other mobs or by spawner blocks (vexes, split slimes, the nether room's blazes) aren't scaled.

No new world needed: update the mod on the server and every player. Mobs already in a run keep their old stats; new rooms get the new ones.

Forge 1.20.1.
