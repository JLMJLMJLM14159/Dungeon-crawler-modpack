# Mana Dash 1.0.0

- **A mana bar** for every player (blue, above the hunger bar). Max mana and mana regeneration are attributes
  (`manadash:max_mana`, `manadash:mana_regen`), so gear can raise them.
- **The Dash Charm**: wear it in a Curios charm slot and press **Dash** (Left Alt) to dash where you're moving,
  for 25 mana.
- `/mana get|set|add|use` commands, and a small API (`com.manadash.Mana.tryUse`) for spells.
- Everything (max mana, regen, dash cost, distance, cooldown, invulnerability) is in
  `serverconfig/manadash-server.toml`.

Needs Curios. Forge 1.20.1.
