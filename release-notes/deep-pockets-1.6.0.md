# Deep Pockets 1.6.0

- New block: the **safe chest** (`deeppockets:safe_chest`). It's green, with a gold padlock and green sparkles, and its menu says "Safe Chest - all Safe". Everything in it is Safe, even during a run, and also when you empty it with Quick Loot.
- Each player gets their own copy of the loot, like with Lootr, so a whole party can loot it. Give it a loot table like a chest: `{LootTable:"..."}`. Lootr leaves it alone.
- The lockbox is now only for mining: a block touching a lockbox still drops Safe items. A chest touching a lockbox no longer gives Safe loot; use a safe chest for that.

Forge 1.20.1. Install on server and client.
