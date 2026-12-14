# Mana Charms (Forge 1.20.1)

Rings and charms you wear in **Curios** slots: the **rings** are the active ones (keys, on-hit and on-kill effects) and use **mana**, the **charms** are passive and free (they change your mana, health, damage or armour).

Needs [Curios](https://modrinth.com/mod/curios) (5.4 or newer) and [Mana Bar](../mana-bar).

- Everything is in the **Mana Charms** creative tab.
- Players get **5 ring slots** and **3 charm slots** (`data/manacharms/curios/slots/ring.json` and `charm.json`; a
  datapack can change the sizes). Rings only go in ring slots, charms only in charm slots.
- You can only wear **one of each**.
- Keys (C, V, Z and X) can be changed in Options > Controls > Key Binds > Mana Charms. A ring's tooltip shows the key it's bound to.
- With too little mana you get "Not enough mana" and nothing happens.

## Rings and charms

| Item | Id | Slot | What it does | Default cost |
|---|---|---|---|---|
| Dash Ring | `dash_ring` | ring | Press **C** to dash where you're moving (WASD), about 5-6 blocks. 0.5 s cooldown. | 25 |
| Leap Ring | `leap_ring` | ring | Press **Jump** (Space) in mid-air to jump again, to about 2.3 blocks. Once per jump. | 15 |
| Shockwave Ring | `shockwave_ring` | ring | Press **V** to knock back and hurt (2 hearts) every mob within 5 blocks. 3 s cooldown. | 40 |
| Seeker Ring | `seeker_ring` | ring | Press **Z**: mobs and chests/barrels within 12 blocks are outlined through walls for 8 s. 10 s cooldown. | 30 |
| Bloodthirst Ring | `bloodthirst_ring` | ring | Each kill gives you 10 mana. | - |
| Mending Ring | `mending_ring` | ring | Repairs the item in your main hand by 2 durability a second, for 1 mana a point, only while your mana is above half. | - |
| Ember Ring | `ember_ring` | ring | Your melee hits set mobs on fire for 4 s. | 4 a hit |
| Frost Ring | `frost_ring` | ring | Your melee hits give Slowness II for 3 s. | 4 a hit |
| Vampire Ring | `vampire_ring` | ring | Your melee hits heal you for 15% of the damage dealt. | 3 a hit |
| Thorns Ring | `thorns_ring` | ring | A mob that hits you takes 3 damage back. | 5 a hit |
| Last Stand Ring | `last_stand_ring` | ring | When a hit leaves you below 30% health: Resistance II and Regeneration II for 5 s. Then not again for 30 s. | 40 |
| Bolt Ring | `bolt_ring` | ring | Press **X** to shoot a magic bolt at what you're looking at (up to 24 blocks): 6 damage to the first mob hit. 3 s cooldown. | 30 |
| Mana Crystal | `mana_crystal` | charm | +50 max mana. | - |
| Flowing Charm | `flowing_charm` | charm | +50% mana regeneration. | - |
| Glass Charm | `glass_charm` | charm | Doubles max mana, halves max health. | - |
| Strength Charm | `strength_charm` | charm | +2 attack damage. | - |
| Vitality Charm | `vitality_charm` | charm | +4 max health (2 hearts). | - |
| Guardian Charm | `guardian_charm` | charm | +3 armour, +1 armour toughness. | - |
| Marksman Charm | `marksman_charm` | charm | Arrows and anything else you shoot or throw (tridents, thrown weapons) do 25% more damage. | - |
| Berserker Charm | `berserker_charm` | charm | +40% attack damage (weapon included), −4 max health. | - |

"Melee hit" means you hit the mob yourself: arrows, ring damage and the other mobs a sweep catches don't set off Ember, Frost or Vampire, and neither does a hit a shield blocks. Vampire only counts the health the mob had left. With too
little mana for an on-hit ring the hit still lands, the ring just does nothing (and says nothing). Thorns and Bolt
deal magic damage, like Shockwave, so they never set off Thorns themselves.

Ids are `manacharms:<id>`. Give one with Starter Kit (`{Count:1b,id:"manacharms:dash_ring"}`), or put it straight
in a slot with `/curios replace ring 0 <player> with manacharms:dash_ring`.

The passive charms use Mana Bar's attributes (`manabar:max_mana`, `manabar:mana_regen`) and `generic.max_health`,
and stack: Mana Crystal + Glass Charm is (100 + 50) x 2 = 300 max mana.

The Seeker Ring outlines containers with a small glowing glass block inside each one (a chest's own model can't be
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
- `[strength]` `strengthDamage`; `[vitality]` `vitalityHealth`; `[guardian]` `guardianArmor`, `guardianToughness`;
  `[marksman]` `marksmanBonus`; `[berserker]` `berserkerDamage`, `berserkerHealthLoss`
- `[ember]` `emberCost`, `emberSeconds`; `[frost]` `frostCost`, `frostTicks`, `frostLevel`; `[vampire]` `vampireCost`,
  `vampireFraction`; `[thorns]` `thornsCost`, `thornsDamage`
- `[laststand]` `lastStandCost`, `lastStandThreshold`, `lastStandTicks`, `lastStandLevel`, `lastStandCooldownTicks`
- `[bolt]` `boltCost`, `boltCooldownTicks`, `boltDamage`, `boltRange`

Mana itself (base max, regen) is set in Mana Bar's config. Passive charm changes apply the next time the charm is put on.

## Adding a charm

1. Register it in `ManaCharms`: its cost (shown in the tooltip), tooltip arguments (`CharmItem.key`
   for a key, `CharmItem.values` for config numbers) and, for a passive charm, its attribute modifiers.
   Use `ring(...)` for an active one, `charm(...)` for a passive one.
2. Add its id to `data/manacharms/tags/items/rings.json` or `charms.json` (that puts it in the Curios ring or charm slot).
3. Add a model, a texture and lang lines (`item.manacharms.<id>` and `item.manacharms.<id>.tooltip`).
4. For an active charm, add a key in `client/CharmKeys` that sends an `AbilityPacket`, and handle it in `Abilities`
   (check `Charms.wears(player, item)`, spend mana with `Mana.tryUse(player, cost)`).

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`. Mana Bar is compiled against from `libs/maven`.

## For add-on makers

- `com.manacharms.api.CharmPowerEvent` (Forge event bus, both sides) is posted whenever a ring or charm's main number
  is used: Bolt, Shockwave and Thorns damage, Dash and Leap strength, Seeker radius, Ember/Frost/Last Stand duration,
  Vampire share, Bloodthirst mana, Mending rate, Marksman bonus and each charm's bonus. Raise `setPower` (1 = as
  configured) to make that item stronger, e.g. by its level ([Charm Leveling](../charm-leveling) does). Mana costs,
  cooldowns and the Glass and Berserker downsides don't change. The tooltip shows "Power +N%" above 100%.
- `com.manacharms.api.CharmUsedEvent` is posted on the server after a ring works: a dash, leap, shockwave, seek, bolt
  or Last Stand.
- Rings don't work while Endless Generation has you downed (entity tag `endlessgeneration_downed`).
