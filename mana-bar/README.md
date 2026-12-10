# Mana Bar (Forge 1.20.1)

A **mana bar** for every player, for other mods (and datapacks) to spend. On its own it only adds the bar and the
`/mana` command; [Mana Charms](../mana-charms) is the first mod that uses it.

No other mods needed.

## Mana

- Shown as a blue bar above the hunger bar (only in survival/adventure). `showManaBar` and `showManaNumbers`
  in `config/manabar-client.toml`.
- Mana comes back by itself, a short moment after you last spent some.
- **Max mana** and **mana regeneration** are attributes, `manabar:max_mana` and `manabar:mana_regen`, so gear
  can raise them (Curios items, armour, potions, anything that adds attribute modifiers). Their base values come
  from the server config.
- You respawn with full mana. In creative, nothing costs mana.

## Server config

`serverconfig/manabar-server.toml` in the world folder (copy it to `defaultconfigs` to use it for new worlds):

| Setting | Default | What it does |
|---|---|---|
| `maxMana` | 100 | Base max mana. |
| `manaRegen` | 10 | Base mana regained per second. |
| `regenDelayTicks` | 20 | Ticks after spending mana before it starts coming back. |

## Commands (permission level 2)

- `/mana get <player>`
- `/mana set <players> <amount>`
- `/mana add <players> <amount>` (negative takes mana away)
- `/mana use <players> <amount>`: takes the mana only from players who have enough, and fails if nobody did.
  For spells made with commands: `execute store success score @s ok run mana use @s 20`, then run the spell
  if the score is 1.

## For other mods

`com.manabar.Mana`: `get`, `max`, `set`, `add` and `tryUse(player, amount)`, which takes the mana and returns
true only if the player had enough. Call them on the server; the bar syncs to the client by itself.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`.
