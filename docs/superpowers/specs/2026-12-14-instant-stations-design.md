# Instant Stations: design

## Why

In co-op, furnaces are shared: two players smelting at once fight over the same three slots. And smelting is slow,
which doesn't suit a dungeon crawler where you smelt between floors. The user wants every furnace-like block to work
like a crafting table: each player gets their own menu, puts in materials and fuel, and everything is done at once.

## Goals

- Furnace, blast furnace, smoker, brewing stand and campfire open a per-player menu instead of their shared one.
- Putting items and fuel in processes everything at once. What can't be processed (no recipe, or not enough fuel)
  stays in the input; fuel that wasn't needed stays in the fuel slot.
- Leftover fuel (part of a coal that wasn't used up) is kept **in that block, for that player only**, and shown as
  the fire icon with how many more items it covers. Another player at the same furnace has their own.
- Closing the menu gives everything in its slots back, like a crafting table. Nothing of a player's is ever left
  in the block except their fuel credit.

## Non-goals

- Truly Modular's workbench (already instant; its one shared item slot is a separate change).
- Crafting table, anvil, smithing table, grindstone, stonecutter, loom, enchanting table: already per-player and
  instant.
- Hopper automation. Hoppers can still feed a vanilla furnace's own hidden slots, which then smelt slowly as before;
  nobody in this modpack can place hoppers, so this is left alone.

## Anti-goals

- Losing items: anything put into a menu must come back (inventory, or dropped at the player's feet when full) on
  close, death, disconnect or the block disappearing.
- Changing Safe/Temporary: something smelted or brewed from a Temporary item is Temporary, like Deep Pockets'
  crafting rule; Safe inputs give Safe outputs.
- Changing fuel values or recipes: coal still covers 8 items in every furnace type, recipes are the game's own
  (modded smelting recipes included).

## Approaches

- **A. Replace the menu on right-click (chosen).** Catch the right-click on these blocks, cancel it, open our own
  menu. Leftover fuel is stored in the block entity's Forge persistent data, keyed by player UUID, so it is saved
  with the block and goes away with it (a dungeon floor's furnace disappears with the floor). No mixins into vanilla
  furnace code.
- B. Mixin into the furnace block entities to make them per-player and instant: touches vanilla ticking, hopper and
  recipe-book code, far more to break, for nothing the player sees.
- C. New blocks that replace the vanilla ones: the template world and dungeon rooms would all need rebuilding.

## Behaviour

### Furnace, blast furnace, smoker

- Menu: 9 input slots (3x3), 1 fuel slot, 9 output slots (3x3, take-only), the fire icon with a number.
- Each one only uses its own recipes: smelting, blasting, smoking.
- Whenever the input or fuel changes, every input item that has a recipe is cooked, in slot order, as long as
  there's room in the output and fuel to burn:
  - Fuel is counted in burn time. A fuel item adds its burn time (Forge's burn time for that recipe type; halved
    for the blast furnace and smoker, as in vanilla). Each cooked item costs its recipe's cooking time. So coal
    covers 8 items in all three, as now.
  - A new fuel item is only burned when the credit left can't cover the next item.
  - What's left of the credit stays in the block for this player. The number on the fire icon is the credit divided
    by the block's standard cooking time (200 ticks for the furnace, 100 for the others), rounded down.
- Smelting XP is given at once, as the items are cooked.
- While anyone has fuel credit left in it, the furnace looks lit; otherwise it looks unlit.

### Brewing stand

- Menu: 3 bottle slots, 1 ingredient slot, 1 fuel slot (blaze powder only), fire icon with brews left.
- Blaze powder gives 20 brews. A brew uses one ingredient and changes every bottle that has a brewing recipe with
  it (Forge's brewing registry, so modded potions work). It repeats while the ingredient still changes a bottle and
  fuel lasts; so normally one brew per ingredient change.
- Bottles are the only output; they stay in their slots.

### Campfire (and soul campfire)

- Only a lit campfire opens the menu; an unlit one works as before. Holding something that lights or puts out a
  campfire (flint and steel, fire charge, shovel, a water bucket or potion) does the vanilla thing instead.
- Menu: 9 input, 9 output, no fuel. Everything with a campfire recipe cooks at once.

### For every station

- Opening: if the vanilla block entity still holds items from before this mod (or from a hopper), they are given
  to the player who opened it, then cleared.
- Shift-click moves stacks between the inventory and the input / fuel slots the usual way; from the output it goes
  to the inventory.
- Closing (or walking away, more than 8 blocks, or the block breaking): everything in the menu's slots goes back to
  the player, dropped at their feet if there's no room.
- Several players can use one block at once; each has their own menu and their own fuel credit.
- Temporary: an output is marked Temporary (Deep Pockets' `deeppockets_temporary` tag) when its input was marked.
  No dependency on Deep Pockets: only the tag is read and written.

## Constraints

- Forge 1.20.1 (47.4.x), ModDevGradle legacyforge like the other mods, Java 17, JUnit 5 for the pure parts.
- Install on server and client (it has its own menus and screens).
- Mod id `instantstations`, name "Instant Stations", version 1.0.0, folder `instant-stations` in the modpack repo.

## Left to the builder

Screen art (reuse the vanilla furnace / brewing textures where they fit; the dungeon theme mod restyles menus
anyway), slot positions, and how the fire number is drawn.
