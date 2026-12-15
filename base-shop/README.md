# Base Shop (Forge 1.20.1)

A shop counter at the base where you buy dungeon materials and sell anything you bring back. Each player has a
balance, shown in the shop and with `/balance`.

- **The counter** opens only at the base: in [Endless Generation](../endless-generation)'s dungeon, or while you're
  in a run, it says "The shop only opens at the base." Craft one from 8 planks around a gold ingot (the example
  dungeon's template world has one by spawn).
- **Buy**: only the materials on the `for_sale` list (by default the 20 basic things dungeon gear is made from: raw
  iron, gold and copper, coal, diamonds, emeralds, ancient debris, crying obsidian, quartz, lapis, redstone, string,
  feathers, flint, leather, bone, gunpowder, blaze rods, oak logs and Bottles o' Enchanting). Click for one,
  shift-click for a stack.
- **Sell**: anything with a price, from your inventory or (with [Deep Pockets](../deep-pockets) 1.9.0+) your Safe
  storage. You get half the item's price, times how much durability it has left, so a sword on its last point of
  durability sells for almost nothing. Enchantments add to the price (a price per level by rarity: common $5,
  uncommon $10, rare $20, very rare $40; treasure ×2, curses nothing), and that's scaled by durability too.
  A container with items in it (a full shulker box) is refused: empty it first.
- **Undo**: the Recent sales tab keeps your last 20 sales. Undo one to get the exact item back and pay back what you
  got for it (if you still have that much). Sales and balances are saved with the world.
- **Truly Modular** items are priced from their parts: each part's material cost × what the material is worth. Mana Charms rings and charms sell for their band (or necklace) and stone.

## Prices

At every server start and `/reload` the shop works out a price for every item from the game's real recipes
(crafting, smelting, blasting, smoking, campfire, stonecutting, smithing): an item costs the cheapest way to make it
from raw materials. Raw materials have set prices in `config/baseshop/raw_prices.json`.

No recipe can make money: making something never gives an item worth more than what went in, and what an item
leaves behind (an empty bucket) is never worth more than the item. Things made in the world rather than in a
crafting grid (filling a bucket or bottle, concrete, copper oxidising...) are listed as `conversions` in the same
file, so they follow the same rule.

Each start writes:

- `logs/baseshop-report.txt`: how many items are priced, which have no price, raw prices a recipe beats, recipe
  loops that would make items from nothing (left unpriced), raw prices below what they leave behind, and recipe
  types the shop can't read.
- `logs/baseshop-prices.csv` (every price and where it came from) and `logs/baseshop-recipes.json`.

## Config

`config/baseshop/raw_prices.json` (made on first start):

```json
{
  "prices": {"minecraft:string": 2, "#minecraft:logs": 1},
  "for_sale": ["minecraft:string"],
  "not_for_sale": [],
  "conversions": [{"inputs": ["minecraft:bucket"], "output": "minecraft:water_bucket", "count": 1}]
}
```

- `prices`: dollars per item, or per tag with `#`. An item's own price beats its tags' prices.
- `for_sale`: what the Buy tab sells. Leave the list out and every raw-priced item is for sale; `not_for_sale`
  takes items off either way. An item a recipe makes more cheaply than its raw price isn't sold.
- `config/baseshop/enchant_prices.json`: `{"minecraft:sharpness": 8}` sets an enchantment's price per level.

A broken file or a mod recipe the shop can't read is skipped and logged; the server keeps the previous prices.

## Commands

- `/balance`: your balance.
- `/balance give <player> <dollars>`: gives some of your money to another player (anyone can use it).
- `/balance <player>`, `/balance set <player> <dollars>`, `/balance add <player> <dollars>`: ops only.

Endless Generation 1.18.0+, Deep Pockets 1.9.0+ and Truly Modular (Modular Item API 1.1.49+) are optional. Forge
1.20.1. Install on server and client.

## Building

```bash
./gradlew build
```
