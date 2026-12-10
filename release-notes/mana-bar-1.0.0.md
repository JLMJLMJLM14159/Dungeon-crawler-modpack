# Mana Bar 1.0.0

The mana half of Mana Dash, as its own mod (Mana Dash is replaced by **Mana Bar + Mana Charms**; remove Mana Dash).

- **A mana bar** for every player (blue, above the hunger bar). Max mana and mana regeneration are attributes
  (`manabar:max_mana`, `manabar:mana_regen`), so gear can raise them.
- `/mana get|set|add|use` commands, and a small API (`com.manabar.Mana.tryUse`) for other mods.
- Max mana, regen and regen delay are in `serverconfig/manabar-server.toml`.

No other mods needed. Forge 1.20.1.
