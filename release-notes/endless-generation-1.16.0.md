# Endless Generation 1.16.0

- **The boss is weaker early and grows with each floor.** On floor 1 it has 35% of its normal health and deals half
  its normal damage; each floor after that adds 20% health and 15% damage. New server config options
  `bossHealthFloor1`, `bossHealthPerFloor`, `bossDamageFloor1` and `bossDamagePerFloor`.
- **Challenge rooms**: rooms whose name starts with `room_challenge` or `loot_challenge` have a start block (a polished
  blackstone pressure plate) and a reward marker (a lodestone). Step on the plate to start 3 waves of mobs (3, then 4,
  then 5), picked from the floor's mobs and scaled like the rest. Beat the last wave and the marker turns into the
  reward chest. Each room can only be won once. If everyone walks more than 24 blocks away, the challenge is called
  off (the mobs stay) and can be tried again. All of it is server config (`challengeStartBlock`,
  `challengeRewardMarker`, `challengeLootTable`, `challengeWaves`, `challengeLeaveDistance`, `challengeMobs`).
- Mobs that come out of a mob spawner, and challenge-wave mobs, are flagged (`endlessgeneration_spawner: 1b` in their
  Forge data), so loot tables and other mods can leave them out of extra rewards. A challenge can't be restarted to farm
  them.
- For other mods: `DungeonParties.runMateIds(player)` and `runMates(player)` say who a player shares their run with.

Forge 1.20.1.
