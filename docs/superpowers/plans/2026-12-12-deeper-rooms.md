# Deeper rooms Implementation Plan

**Goal:** rooms that unlock by floor, 8 new rooms, lower boss arena, spiders and creepers.
**Spec:** docs/superpowers/specs/2026-12-12-deeper-rooms-design.md

## Task 1: Endless Generation 1.7.0 floor gating
- `RoomLibrary.minFloor(String fileName) -> int`: 1 unless a `_`-separated part matches `f\d+` (after the type
  part); `RoomTemplate` gets `int minFloor`.
- `Planner.weight(...)` returns 0 when `run.floor < template.minFloor()` (pass the template's minFloor in).
- JUnit tests: `minFloor("room_f3_forge")==3`, `minFloor("room_hall")==1`, `minFloor("room_fancy")==1`,
  `minFloor("corridor_f12_x")==12`; weight 0 below the floor, normal from it.
- Lower the mod's own `boss_arena.nbt` to 8 tall; README: floor tag section, boss advice; version 1.7.0;
  copy to the repo's `endless-generation/`; release notes `endless-generation-1.7.0.md`.

## Task 2: example dungeon rooms
- `make_rooms.py`: boss arena h=8 (pillars to y=6); spiders and creepers added to corridors and rooms;
  8 new rooms with mobs/chests; new chest loot tables if needed. Regenerate.
- README table and notes; requires Endless Generation 1.7.0 for the floor rooms.

## Task 3: check in game, release
- Test env: new rooms load; floor-3 room never on floor 1 and appears on floor 3+; arena fight reachable;
  creeper explosion breaks nothing locked.
- Push; release notes `example-dungeon-1.0.12.md`; download page cards (EG jar, example zip).
