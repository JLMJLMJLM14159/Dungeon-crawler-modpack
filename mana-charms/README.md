# Mana Charms (Forge 1.20.1)

Charms you wear in a **Curios charm slot** that do things for **mana**.

Needs [Curios](https://modrinth.com/mod/curios) (5.4 or newer) and [Mana Bar](../mana-bar).

- All charms are in the **Mana Charms** creative tab.
- Players get **3 charm slots** (`data/manacharms/curios/slots/charm.json`; a datapack can change the size).
- You can only wear **one of each** charm.
- Keys can be changed in Options > Controls > Key Binds > Mana Charms. A charm's tooltip shows the key it's bound to.
- With too little mana you get "Not enough mana" and nothing happens.

## Charms

| Charm | Id | What it does | Default cost |
|---|---|---|---|
| Dash Charm | `dash_charm` | Press **C** to dash where you're moving (WASD), about 5-6 blocks. 0.5 s cooldown. | 25 |
| Leap Charm | `leap_charm` | Press **Jump** (Space) in mid-air to jump again, to about 2.3 blocks. Once per jump. | 15 |
| Shockwave Charm | `shockwave_charm` | Press **V** to knock back and hurt (2 hearts) every mob within 5 blocks. 3 s cooldown. | 40 |
| Seeker Charm | `seeker_charm` | Press **Z**: mobs and chests/barrels within 12 blocks are outlined through walls for 8 s. 10 s cooldown. | 30 |
| Bloodthirst Charm | `bloodthirst_charm` | Each kill gives you 10 mana. | - |
| Mending Charm | `mending_charm` | Repairs the item in your main hand by 2 durability a second, for 1 mana a point, only while your mana is above half. | - |
| Mana Crystal | `mana_crystal` | +50 max mana. | - |
| Flowing Charm | `flowing_charm` | +50% mana regeneration. | - |
| Glass Charm | `glass_charm` | Doubles max mana, halves max health. | - |

Ids are `manacharms:<id>`. Give one with Starter Kit (`{Count:1b,id:"manacharms:dash_charm"}`), or put it straight
in a slot with `/curios replace charm 0 <player> with manacharms:dash_charm`.

The passive charms use Mana Bar's attributes (`manabar:max_mana`, `manabar:mana_regen`) and `generic.max_health`,
and stack: Mana Crystal + Glass Charm is (100 + 50) x 2 = 300 max mana.

The Seeker Charm outlines containers with a small glowing glass block inside each one (a chest's own model can't be
outlined). They are removed when the time runs out, and any left over after a crash are removed when the world loads.

## Server config

`serverconfig/manacharms-server.toml` in the world folder (copy it to `defaultconfigs` to use it for new worlds).
Every number above is in it, in a section per charm:

- `[dash]` `dashCost`, `dashCooldownTicks`, `dashStrength`, `dashLift`, `dashInAir`, `dashInvulnerableTicks`
- `[leap]` `leapCost`, `leapAirJumps`, `leapStrength`
- `[shockwave]` `shockwaveCost`, `shockwaveCooldownTicks`, `shockwaveRadius`, `shockwaveStrength`, `shockwaveDamage`
- `[bloodthirst]` `bloodthirstMana`
- `[seeker]` `seekerCost`, `seekerCooldownTicks`, `seekerRadius`, `seekerDurationTicks`, `seekerContainers`
- `[mending]` `mendingPointsPerSecond`, `mendingManaPerPoint`, `mendingMinManaFraction`
- `[passive]` `manaCrystalMaxMana`, `flowingRegenBonus`, `glassManaMultiplier`, `glassHealthMultiplier`

Mana itself (base max, regen) is set in Mana Bar's config. Passive charm changes apply the next time the charm is put on.

## Adding a charm

1. Register it in `ManaCharms` with `charm(...)`: its cost (shown in the tooltip), tooltip arguments (`CharmItem.key`
   for a key, `CharmItem.values` for config numbers) and, for a passive charm, its attribute modifiers.
2. Add its id to `data/manacharms/tags/items/charms.json` (that puts it in the Curios charm slot).
3. Add a model, a texture and lang lines (`item.manacharms.<id>` and `item.manacharms.<id>.tooltip`).
4. For an active charm, add a key in `client/CharmKeys` that sends an `AbilityPacket`, and handle it in `Abilities`
   (check `Charms.wears(player, item)`, spend mana with `Mana.tryUse(player, cost)`).

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`. Mana Bar is compiled against from `libs/maven`.
