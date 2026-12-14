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

- During a dungeon run, everything you pick up or loot (chests, Lootr, Quick Loot) goes into **Temporary** (except what comes out of a safe chest, and what you mine).
- Temporary items are **locked**: you can see them in the panel, but you can't take them out, put them on your
  hotbar, wear them, craft with them or shoot them until they're safe. Clicking a loot item in a dungeon chest puts
  it straight into Temporary.
- **Dying doesn't touch Temporary** while a run-mate is still going: if they beat the floor, your Temporary becomes
  Safe with theirs.
- **Leave the run without beating the floor** (give up, die solo, or the whole party goes down) and you keep half of Temporary: every stack is halved (rounded up, so 3 becomes 2 and 1 stays 1)
  and moved into Safe. Tools and armour are all kept, but each loses half the durability it had left (rounded up,
  so 3 uses left becomes 2).
- **Go down to the next floor** (step on the way down after beating the boss) and Temporary moves into Safe: those
  items are yours for good. Loot from the boss room and its chest is included.
- Outside the dungeon (or without Endless Generation installed) everything is Safe.
- **Safe chest** (`deeppockets:safe_chest`, placed by dungeon builders): a green chest with a gold padlock and green
  sparkles. Everything in it is Safe, also during a run and also when emptied with Quick Loot: a reward you earned. The
  menu says so ("Safe Chest - all Safe"). Each player gets their own copy of the loot, like with Lootr,
  so a whole party can loot it. Give it a loot table like a chest: block entity data `{LootTable:"..."}` (fixed
  `Items` work too, and everyone gets a copy of those). Lootr leaves it alone. It can't be broken.
- **Mining is Safe.** In a run, whatever a block drops when you break it (ore, stone, anything) is Safe, and stays
  Safe while it lies on the ground (see below). Breaking a chest, barrel or other container doesn't make what's inside
  it Safe. (Lockboxes did this for the blocks they touched before 1.7.0; `deeppockets:lockbox` now does nothing and is
  only kept so rooms that have them still load.)
- **Strongbox** (`deeppockets:strongbox`, placed by dungeon builders, for example in a rest room): right-click it
  during a run and everyone in your run gets their Temporary moved into Safe ("The strongbox keeps your finds safe.").
  Then the strongbox is gone. A run-mate who's offline gets it when they log back in, if the run is still going.
  Outside a run it does nothing ("Only works during a run").
- **Safe stays Safe.** In a run, a Safe item you drop, a Safe arrow or trident you throw or shoot, and the drops of
  blocks you mine stay Safe while they lie in the world. Whoever picks one up gets it in their Safe. These items
  don't stack on the ground with other people's items. If you die, give up or go down a floor, the ones still lying in loaded chunks come back
  to your Safe as they are. The mark lives on the dropped item in the world, not on the item, so it still stacks
  normally once picked up.

## Using the panel

The panel sits to the right of the inventory (and of chests and other containers), out of the way of the Curios slots;
it only moves to the left when there's no room on the right.

- Storage is **sorted**: by default weapons, armour, tools, ammo, food, potions, charms, materials, blocks, then
  everything else. Inside each group items go A–Z, and the most worn copy of an item comes first. Change it in
  `config/deeppockets-common.toml` (restart the game or server after editing):
  - `sortMode`: `KIND` (the default), `NAME` (A–Z only), `COUNT` (biggest stacks first, then A–Z) or `OFF` (not
    sorted; new items go at the end).
  - `groupOrder`: the order of the kinds for `KIND`, e.g. `["FOOD", "WEAPON"]` puts food first, then weapons, then
    the rest in the usual order. Kinds: `WEAPON`, `ARMOUR`, `TOOL`, `AMMO`, `FOOD`, `POTION`, `CHARM`, `MATERIAL`,
    `BLOCK`, `OTHER`.
- **Click** a slot: take a stack onto your cursor. **Right-click**: half a stack.
- **Shift-click** a slot: move a stack to where shift-click would send it (into the open chest, into the Modular
  Workbench's material slot, onto the hotbar, ...).
- Click the panel while holding a stack: put it away. Right-click: put one away.
- **Shift-click** an item in a chest: straight into storage.
- The **search** box filters by name; `@modid` filters by mod. Right-click it to clear it. Scroll to see more.
- The recipe book sees what's in storage and fills the crafting grid from it.
- Bows and crossbows shoot arrows straight from Safe storage.
- Menus that fill the whole window show the panel where the inventory slots were. Workbench Steps' Modular Workbench
  gives it all the free space above the hotbar.
- Leftover materials from Truly Modular's workbench, and items left in a crafting grid when you close it, go back
  into storage.

Install it on the server **and** on every client.

## For other mods

Items that go into a player's inventory through `Inventory.add` (pickups, `/give`, most mods) go into storage.
Endless Generation's run events (`com.endlessgeneration.api.DungeonRunEvent`) decide when Temporary is kept or lost.

Other mods can read and spend what's in a player's Safe storage (server side), with
`com.deeppockets.api.DeepPocketsApi`: `countSafe(player, stack -> ...)` and `takeSafe(player, stack -> ..., n)`, which
removes up to `n` matching items and returns how many it took. Temporary is never touched. Dungeon Skills uses it so
`/respec` can be paid from storage. From 1.9.0 there's also `safeContents(player)` (each kind of item in Safe and how
many) and `giveSafe(player, stack)` (puts a stack into Safe); Base Shop uses them to sell from and buy into storage.

A screen can choose where the panel goes with a public method `int[] deepPocketsArea()` returning
`{x0, y0, x1, y1}` in screen coordinates (or `null` for the default). Deep Pockets finds it by name, so no
dependency is needed.

## Building

```
./gradlew build
```

The jar is in `build/libs`. Endless Generation's jar is in `libs/maven` (only needed to compile; Deep Pockets runs
without it).
