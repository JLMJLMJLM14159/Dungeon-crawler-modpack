# Personal Workbench: design

## Why

Truly Modular's workbench (miapi 1.1.49) keeps the item being worked on in the table itself. Every menu opened on
that table loads from and writes to the same slot, so in co-op a second player who opens the table gets the first
player's item, and both edit it. Breaking the table while someone is using it also duplicates the item: the table
drops its stored copy and the menu returns the player's copy on close. The user wants each player to have their own
workbench, like a crafting table.

## Goals

- Each player's workbench menu has its own item slot. What you put in comes back to you on close (Truly Modular
  already returns the menu's item on close; it just also keeps a copy in the table).
- The table never stores anyone's item, so nothing is shared, duplicated or dropped when it breaks.
- An item still stored in a table from before the mod is given to the next player who opens it.

## Non-goals / anti-goals

- No change to crafting, modules, stats or the Workbench Steps screen (it only uses the menu's own slot).
- The item no longer sits on top of the table while you work (it was the shared copy). Accepted.
- Must never lose an item.

## Approaches

- **A. Mixin into the workbench menu (chosen).** In `smartin.miapi.client.gui.crafting.CraftingScreenHandler` and its
  `ModifyingSlot`, redirect every `ModularWorkBenchEntity.getItem()` to the menu's own slot, and every `setItem` /
  `saveAndSync` to do nothing. The menu's checks ("is my item the same as the table's?") then always agree, so it
  never writes or syncs the table. Small, touches only the menu.
- B. A separate per-player storage keyed by UUID in the table: more state, same effect, nothing gained.
- C. Replace the block: the template world and dungeons would need rebuilding.

## Behaviour

- Open the table: if it still holds an old item, that item goes to the opener's inventory (dropped if full) and the
  table is cleared. The menu starts empty.
- Use it as before. Close: the item comes back (Truly Modular's own close code).
- Several players can use one table at once, each with their own item.

## Constraints

- Forge 1.20.1, ModDevGradle legacyforge like the other mods, mixins with a refmap. Needs Truly Modular 1.1.49+
  (miapi); if miapi is missing the mod does nothing (mixin config not required).
- Mod id `personalworkbench`, name "Personal Workbench", version 1.0.0, folder `personal-workbench`.
  Install on server and client.
