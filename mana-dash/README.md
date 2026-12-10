# Mana Dash (Forge 1.20.1)

A **mana bar** for every player, and the **Dash Charm**: wear it in a Curios charm slot and press **Dash**
(Left Alt by default) to dash in the direction you're moving, for mana.

Needs [Curios](https://modrinth.com/mod/curios) (5.4 or newer).

## Mana

- Shown as a blue bar above the hunger bar (only in survival/adventure). `showManaBar` and `showManaNumbers`
  in `config/manadash-client.toml`.
- Mana comes back by itself, a short moment after you last spent some.
- **Max mana** and **mana regeneration** are attributes, `manadash:max_mana` and `manadash:mana_regen`, so gear
  can raise them (Curios items, armour, potions, anything that adds attribute modifiers). Their base values come
  from the server config.
- You respawn with full mana. In creative, spells and dashes cost nothing.

## Dash Charm

- Equip it in a **charm** slot (Curios inventory). The mod gives players one charm slot.
- Press **Dash** to dash where you're moving (WASD); with no movement key held, straight ahead. On the ground
  it's about 5-6 blocks.
- Costs 25 mana, with a 0.5 s cooldown. With too little mana you get "Not enough mana" and nothing happens.
- The key can be changed in Options > Controls > Key Binds > Mana Dash.
- Give it to players from the start with Starter Kit (`{Count:1b,id:"manadash:dash_charm"}`), or with
  `/curios replace charm 0 <player> with manadash:dash_charm` to put it straight in the slot.

## Server config

`serverconfig/manadash-server.toml` in the world folder (copy it to `defaultconfigs` to use it for new worlds):

| Setting | Default | What it does |
|---|---|---|
| `maxMana` | 100 | Base max mana. |
| `manaRegen` | 10 | Base mana regained per second. |
| `regenDelayTicks` | 20 | Ticks after spending mana before it starts coming back. |
| `dashCost` | 25 | Mana per dash. |
| `dashCooldownTicks` | 10 | Ticks between dashes. |
| `dashStrength` | 1.5 | How hard a dash pushes you (blocks per tick). |
| `dashLift` | 0.15 | Small hop when dashing from the ground, so friction doesn't eat the dash. |
| `dashInAir` | true | Whether you can dash in mid-air. |
| `dashInvulnerableTicks` | 0 | Ticks of invulnerability after a dash. |

## Commands (permission level 2)

- `/mana get <player>`
- `/mana set <players> <amount>`
- `/mana add <players> <amount>` (negative takes mana away)
- `/mana use <players> <amount>`: takes the mana only from players who have enough, and fails if nobody did.
  For spells made with commands: `execute store success score @s ok run mana use @s 20`, then run the spell
  if the score is 1.

## For other mods

`com.manadash.Mana`: `get`, `max`, `set`, `add` and `tryUse(player, amount)`, which takes the mana and returns
true only if the player had enough.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`.
