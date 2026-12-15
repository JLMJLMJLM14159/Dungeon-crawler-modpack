# Instant Stations (Forge 1.20.1)

Furnaces, blast furnaces, smokers, brewing stands and campfires work like a crafting table: each player who
right-clicks one gets their own menu, puts things in, and everything is done at once. Several players can use the
same block at the same time.

- **Furnace, blast furnace, smoker**: 9 input slots, 1 fuel slot, 9 output slots. Everything that has a recipe for
  that block is cooked straight away, as long as there's fuel and room in the output. What can't be cooked stays in
  the input; fuel that wasn't needed stays in the fuel slot. Fuel works as before: coal covers 8 items in all three,
  and a new piece is only burned when it's needed. Smelting XP is given at once.
- **Leftover fuel** (the part of a coal that wasn't used up) is kept in that block, for you only. The flame shows how
  many more items it covers. Another player at the same furnace has their own. The furnace looks lit while anyone
  has leftover fuel in it.
- **Brewing stand**: 3 bottles, an ingredient and blaze powder (20 brews each, kept per player like furnace fuel).
  Each ingredient brews all the bottles it can at once. Modded potions work (Forge's brewing recipes).
- **Campfire**: a lit campfire opens a menu with 9 input and 9 output slots and cooks everything at once, no fuel.
  Lighting it or putting it out (flint and steel, fire charge, shovel, water bucket, potion) works as before.
- **Closing** the menu, walking away, or the block being broken gives everything back, like a crafting table
  (dropped at your feet if your inventory is full). Nothing of yours stays in the block except leftover fuel.
- **Hoppers** (and droppers, hopper minecarts) work on the same sides as vanilla, and everything they bring is done
  at once:
  - Furnace, blast furnace, smoker: a hopper above feeds the input, one at the side the fuel, one below takes out
    what's cooked. Hopper cooking has its own leftover fuel in the block, separate from every player's. Its XP waits
    in the block: the next player to open it gets it (and anything still in the output), or it drops when the block
    is broken.
  - Brewing stand: a hopper above feeds the ingredient, one at the side bottles and blaze powder (20 brews each,
    kept for hoppers), one below takes out bottles once they've been brewed; bottles still waiting for an ingredient
    stay put. Opening a stand with no ingredient in it gives you the bottles waiting there.
  - Campfires don't take hoppers, as in vanilla.
- **Deep Pockets**: something cooked or brewed from a Temporary item is Temporary too (only the item mark is read;
  Deep Pockets isn't needed).
- Sneak-clicking with an item in hand places blocks against a station as usual.

Install on server and client. No other mods needed.

## Building

```bash
./gradlew build
```

The jar is `build/libs/instantstations-1.20.1-1.1.1.jar`. The cooking and brewing rules are plain Java with
JUnit tests (`./gradlew test`).
