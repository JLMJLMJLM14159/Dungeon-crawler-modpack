# Deep Pockets (Forge 1.20.1)

Your inventory becomes a big storage with two parts: **Safe** and **Temporary**. The 27 main inventory slots go
away; you keep your hotbar, armour and offhand. Everything else lives in storage, shown in a panel next to every
menu that has your inventory in it (your inventory, chests, crafting tables, furnaces, the Modular Workbench, ...).

## Stacking

- Every slot in storage holds up to **512** of the same item. More than 512 shows as several slots next to each other.
- Items that normally stack to 16 (ender pearls, eggs, signs, ...) and items that normally don't stack at all
  (potions, enchanted books, totems, buckets, music discs, ...) stack to 512 too.
- Anything with **durability** (swords, tools, armour, bows, ...) never stacks: one slot each.
- Taken out onto the hotbar or into a menu, items go back to their normal stack size.

## Safe and Temporary (with Endless Generation)

- During a dungeon run, everything you pick up, loot (chests, Lootr, Quick Loot) or craft from temporary items goes
  into **Temporary**. Items you take out of Temporary are marked "Temporary" in red in their tooltip.
- **Die or give up** and Temporary is gone, along with every item still marked Temporary that you carry (hotbar,
  armour, offhand, ender chest).
- **Beat the floor's boss** and Temporary moves into Safe, and the marks come off: those items are yours for good.
- Outside the dungeon (or without Endless Generation installed) everything is Safe.

## Using the panel

- **Click** a slot: take a stack onto your cursor. **Right-click**: half a stack.
- **Shift-click** a slot: move a stack to where shift-click would send it (into the open chest, into the Modular
  Workbench's material slot, onto the hotbar, ...).
- Click the panel while holding a stack: put it away. Right-click: put one away.
- **Shift-click** an item in a chest: straight into storage.
- The **search** box filters by name; `@modid` filters by mod. Right-click it to clear it. Scroll to see more.
- The recipe book sees what's in storage and fills the crafting grid from it.
- Bows and crossbows shoot arrows straight from storage (Temporary ones first).
- Menus that fill the whole window (like Workbench Steps' Modular Workbench) show a smaller panel where the
  inventory slots were.
- Leftover materials from Truly Modular's workbench, and items left in a crafting grid when you close it, go back
  into storage.

Install it on the server **and** on every client.

## For other mods

Items that go into a player's inventory through `Inventory.add` (pickups, `/give`, most mods) go into storage.
Endless Generation's run events (`com.endlessgeneration.api.DungeonRunEvent`) decide when Temporary is kept or lost.

## Building

```
./gradlew build
```

The jar is in `build/libs`. Endless Generation's jar is in `libs/maven` (only needed to compile; Deep Pockets runs
without it).
