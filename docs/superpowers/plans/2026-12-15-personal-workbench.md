# Personal Workbench Implementation Plan

**Goal:** Forge 1.20.1 mod `personalworkbench`: Truly Modular's workbench menu keeps its item per player, never in the table.

**Spec:** `docs/superpowers/specs/2026-12-15-personal-workbench-design.md`

**Tech:** Forge 1.20.1-47.4.29, ModDevGradle legacyforge 2.0.149, Java 17, Mixin 0.8.5; miapi 1.1.49 compile-only from Modrinth maven.

## Global Constraints

- Repo `/home/user/personal-workbench-1.20.1`, mirrored to `personal-workbench/`. Version 1.0.0, MIT.
- Mixins target `smartin.miapi.client.gui.crafting.CraftingScreenHandler` and `CraftingScreenHandler$ModifyingSlot`
  (common side). The mixin plugin skips them when miapi isn't loaded.
- No pure logic to unit test: verification is in game (two-menu check via `/data get block`, old-item handover,
  break-while-open).

### Task 1: Scaffold and the mixins
- Build files from instant-stations plus the mixin block (from broken-weapon-icons) and miapi/architectury compileOnly.
- `CraftingScreenHandlerMixin`: @Redirect all `ModularWorkBenchEntity.getItem()` → `this.inventory.getItem(0)`;
  all `setItem(ItemStack)` and `saveAndSync()` → no-op; @Inject constructor TAIL (server side): old table item →
  opener (`placeItemBackInInventory`), table cleared and synced.
- `ModifyingSlotMixin`: redirect `setItem` / `saveAndSync` → no-op.
- In game: put an item in, check `/data get block` shows no stored item; close → item back; old item handed over;
  break the table while open → exactly one copy comes back. Screenshots.

### Task 2: Docs and release
- README, release note `personal-workbench-1.0.0.md`, modpack README row, mirror, push, CI, page card.
