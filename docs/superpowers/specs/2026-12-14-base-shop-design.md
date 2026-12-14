# Base Shop — design

Status: approach C chosen in chat 2026-12-14; this doc awaits approval.

## Why
Between runs, players turn what they found into money and buy the basic materials they need. Prices must be
predictable and impossible to exploit (no buy-craft-sell or loop profits), and a mis-click must never lose anything.

## Goals
- A shop at the base: buy basic (raw) materials, sell anything that has a price.
- One balance per player, shown in the shop and with `/balance`.
- Raw prices set by hand; every crafted thing costs the raw materials in it.
- Selling pays half; tools, weapons and armour pay half x durability left.
- Undo for sales.
- Truly Modular items priced from their parts' materials.
- A report of every pricing problem, and of recipes/raw items not obtainable in the dungeon.

## Non-goals / anti-goals
- No buying crafted items, rings, charms or Truly Modular items (buy materials, craft yourself).
- No shop in the dungeon or during a run.
- Anti-goal: any sequence of buy/craft/smelt/sell that ends with more money than it started.
- Anti-goal: a sale that can't be taken back by accident (until it scrolls out of the undo list).

## The mod: `baseshop` ("Base Shop"), Forge 1.20.1, server + client
Optional integrations (soft, by reflection or separate bridge classes, like Deep Pockets' EgBridge):
Endless Generation (no shop in a run / the dungeon), Deep Pockets (sell from Safe storage, bought items go to Safe),
Modular Item API (Truly Modular pricing).

### Opening the shop
- Block `baseshop:shop_counter` (a counter with a till), right-click to open. A normal, mineable block, so a server
  admin can place it anywhere; the example dungeon's base gets one. (My call: a block rather than a command, so
  the shop lives at the base.)
- Refused (message above the hotbar) in the Endless Generation dungeon dimension or while in a run.

### Money
- Balance per player in a SavedData, in cents (long). Shown as `$12.50`.
- `/balance` shows yours. Ops: `/balance <player>`, `/balance set|add <player> <amount>`.

### Prices
- Raw prices: `config/baseshop/raw_prices.json` (`"minecraft:string": 5`, also `#tag` entries). Generated with my
  draft on first start; the user edits it. A "raw" item is one no recipe makes, plus overrides listed in the file.
- Crafted prices worked out at server start (and `/reload`) from the server's real recipes: crafting (shaped,
  shapeless), smelting/blasting/smoking/campfire, stonecutting, smithing (transform). Other recipe types are
  ignored and listed in the report.
- Price of an item = the cheapest of: its raw price (if it has one) and, for each recipe that makes it,
  (sum of cheapest input prices − value of items left in the grid, e.g. buckets) / output count.
  Ingredients with several options use the cheapest option. Computed by repeated relaxation until nothing gets
  cheaper (handles loops like ingot ⇄ block). Smelting fuel isn't counted.
- Because every price is the cheapest route and selling pays half, no route can turn money into more money.
  Pinned by tests (see Testing).
- Items with no route from a priced raw item have no price: can't be sold, listed in the report.
- Rings and charms (no recipe) get raw prices in the draft too (sell only).
- Prices are fractional internally (double), shown and paid in cents, rounded down when selling.

### Buying
- Buy tab: every raw item that has a price and isn't on `not_for_sale` (config list; empty by default; netherite scrap
  etc. are simply priced high). Search box. Click = 1, shift-click = a stack. Buy price = its price, rounded up to a cent.
- Bought items go where picked-up items go (Deep Pockets Safe outside a run, else inventory / dropped if full).

### Selling
- Sell tab: the player's sellable stacks (inventory, and Deep Pockets Safe storage when installed), each with its
  sale value. Click = sell 1, shift-click = sell the stack. Hotbar/armour/offhand items too, but not equipped curios.
- Value = floor((price + enchantment value) / 2 × durability left) per item, where durability left =
  (max − damage) / max for damageable items, else 1. So a Sharpness V sword at 1 durability still sells for ~0.
  Other NBT adds nothing (and isn't lost: see undo).
- Enchantment value = Σ over its enchantments of (price per level × level). Price per level comes from
  `config/baseshop/enchant_prices.json` (per enchantment id); anything not listed uses a default by rarity
  (draft: common $5, uncommon $10, rare $20, very rare $40 per level; treasure ×2; curses $0). Tuned in the review.
- Enchanted books are priced the same way (book price + enchantments), durability 1.
- Value grows in a straight line with level, so combining two books on an anvil (IV + IV → V) is always worth less
  than the two books: no anvil loop. Levels above vanilla max (Max Enchanting) follow the same line.
- Note: enchanting at a table turns XP and lapis into sellable value. That's money from play (like selling loot),
  not a buy-craft-sell loop, since XP can't be bought.
- Truly Modular items: price = Σ over modules of (module material cost × material's item price), then × durability.
- Items with no price can't be sold (shown greyed with "No price").

### Undo
- "Recent sales" list (last 20 per player, kept in the SavedData, survives restarts): item (exact stack, NBT
  included), money received, Undo button.
- Undo gives back the exact stack and takes back exactly what was paid. If the balance is too low it's refused with
  a message. Undo only at a shop counter.

### Report
- Written at start to `logs/baseshop-report.txt`:
  - items with no price (no route from raw),
  - raw items that a recipe can make cheaper than their raw price (the raw price is then ignored),
  - recipe types that were ignored,
  - items whose price comes from a loop only (sanity check),
  - count of priced items.
- Offline (not in the mod): I run the mod in the test pack, take the report and the full price list, and add
  "not obtainable in the dungeon": raw items that no example-dungeon loot table, mob drop or room block gives, and
  the recipes that need them. Sent to the user as a page to review before release; raw prices tuned from it.

## Testing
- Pure Java pricing engine (no Minecraft types) with JUnit: cheapest route, loops (ingot ⇄ block, 9 ⇄ 1), several
  outputs, remainders, alternative ingredients, unreachable items, raw-vs-recipe conflict, and a property test:
  for random recipe graphs, for every recipe Σ inputs ≥ output price × count (no profit by crafting), and selling
  at half never beats the cost of buying inputs.
- Pure Java money rules: sell value with durability, rounding, undo with too little balance.
- In game: buy, sell from inventory and Deep Pockets, undo, refused in the dungeon, a Truly Modular sword price,
  a damaged pickaxe price, /balance.

## Approaches considered
- A: prices worked out at server start from the real recipes. B: a fixed price list made offline. C: A plus a one-off
  offline review. **C chosen** (user): always matches the pack's real recipes; the review catches silly prices before
  release.

## Calls left to the builder / made by me
- Screen layout details, block model and texture.
- Fuel not counted in smelting prices.
- Enchantment draft prices by rarity and the straight-line-per-level rule (user asked for enchantments to count,
  at half like everything else, times durability).
- Undo history of 20 sales; buy prices round up and sale values round down to the cent.
- Balance commands other than plain `/balance` are ops-only.
- "Sell anything" means anything with a price. Items with no price are listed in the report, and raw prices
  get filled in during the review until the list holds only things that shouldn't be sellable (e.g. bedrock).
- The "not obtainable in the dungeon" analysis is done offline from loot tables, mob drops and room blocks,
  not inside the mod.
- Mod name `baseshop`.
