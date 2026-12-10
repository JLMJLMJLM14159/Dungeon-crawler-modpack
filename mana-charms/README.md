# Mana Charms (Forge 1.20.1)

Charms you wear in a **Curios charm slot** that do things for **mana**. More charms will be added.

Needs [Curios](https://modrinth.com/mod/curios) (5.4 or newer) and [Mana Bar](../mana-bar).

All charms are in the **Mana Charms** creative tab. The mod gives players one charm slot.

## Dash Charm (`manacharms:dash_charm`)

- Press **Dash** (Left Alt by default) to dash where you're moving (WASD); with no movement key held, straight
  ahead. On the ground it's about 5-6 blocks.
- Costs 25 mana, with a 0.5 s cooldown. With too little mana you get "Not enough mana" and nothing happens.
- The key can be changed in Options > Controls > Key Binds > Mana Charms.
- Give it to players from the start with Starter Kit (`{Count:1b,id:"manacharms:dash_charm"}`), or with
  `/curios replace charm 0 <player> with manacharms:dash_charm` to put it straight in the slot.

## Server config

`serverconfig/manacharms-server.toml` in the world folder (copy it to `defaultconfigs` to use it for new worlds):

| Setting | Default | What it does |
|---|---|---|
| `dashCost` | 25 | Mana per dash. |
| `dashCooldownTicks` | 10 | Ticks between dashes. |
| `dashStrength` | 1.5 | How hard a dash pushes you (blocks per tick). |
| `dashLift` | 0.15 | Small hop when dashing from the ground, so friction doesn't eat the dash. |
| `dashInAir` | true | Whether you can dash in mid-air. |
| `dashInvulnerableTicks` | 0 | Ticks of invulnerability after a dash. |

Mana itself (max, regen) is set in Mana Bar's config.

## Adding a charm

1. Register a `CharmItem` in `ManaCharms.ITEMS` (pass its config cost so the tooltip shows it).
2. Add its id to `data/manacharms/tags/items/charms.json` (that puts it in the Curios charm slot).
3. Add a model, a texture and lang lines (`item.manacharms.<id>` and `item.manacharms.<id>.tooltip`).
4. For its effect, check `Charms.wears(player, item)` and spend mana with `Mana.tryUse(player, cost)`.
   A key press goes client → server through `Network`, like `DashPacket`.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`. Mana Bar is compiled against from `libs/maven`.
