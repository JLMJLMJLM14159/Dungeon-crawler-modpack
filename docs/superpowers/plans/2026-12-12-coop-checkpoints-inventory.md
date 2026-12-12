# Co-op, checkpoints, inventory Implementation Plan
**Spec:** docs/superpowers/specs/2026-12-12-coop-checkpoints-inventory-design.md

## Task 1: Broken Weapon Icons 1.0.0 (new client mod)
Mixin/renderer so `weaponleveling:broken_item` in GUIs draws the contained stack, plus a crack overlay. Check in game
with a broken Truly Modular sword and a broken vanilla sword. Release + download card.

## Task 2: EG 1.8.0 refill + Waystone
- `Refill.apply(ServerPlayer)`: health max, food 20, saturation 5, mana max via ManaCompat when manabar loaded.
  Called on start, next floor, end of run (home).
- `Run`/`DungeonData`: per-player checkpoint floor. `start` begins at checkpoint floor.
- Item `endlessgeneration:waystone`, recipe JSON, lang, texture. Pure rule `Checkpoints.canSet(current, checkpoint)`
  unit-tested. Example dungeon: crying obsidian in vault (~15%) and ores (~4%) tables.

## Task 3: EG 1.9.0 parties
Party data (leader, members, invites) saved in DungeonData; `/party` commands; run shared by members; death handling
(spectator, temp loss via event hook for Deep Pockets), next-floor rejoin; run ends when no member alive. Pure rules
(PartyRules) unit-tested. Two-client test.

## Task 4: Deep Pockets 1.0.0
Capability with Safe/Temporary maps (item key -> long count), menu/screen with scroll + search, sync packets,
pickup routing in the dungeon, temp marks, death/give-up/floor-clear hooks via EG events. Unit tests on the storage
model. In-game checks.
