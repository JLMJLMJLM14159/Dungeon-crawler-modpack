# Base Shop 1.0.0

A shop counter at the base: buy dungeon materials and sell whatever you bring back.

- **Balance**: each player has one, shown in the shop and with `/balance` (ops can `/balance set` and `/balance add`).
- **Buy**: the 20 basic materials dungeon gear is made from (raw ores, diamonds, emeralds, ancient debris, crying obsidian, string, feathers, leather, bone, gunpowder, blaze rods, oak logs and more). Shift-click for a stack.
- **Sell**: anything with a price, from your inventory or your Deep Pockets Safe, for half its price × the durability it has left. Enchantments count too, scaled by durability. Full containers are refused.
- **Undo**: your last 20 sales can be undone from the Recent sales tab, to get the exact item back.
- **Prices** come from the game's real recipes, so a crafted item costs what its raw materials do, and no recipe can make money. Truly Modular items are priced from their parts. Raw prices and the buy list are in `config/baseshop/raw_prices.json`; a report of every price is written to `logs/` on each start.
- The counter only opens at the base, not in the dungeon. Craft it from 8 planks around a gold ingot.

Optional: Endless Generation 1.18.0+, Deep Pockets 1.9.0+, Truly Modular. Forge 1.20.1. Install on server and client.
