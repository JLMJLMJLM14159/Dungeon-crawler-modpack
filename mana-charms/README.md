# Mana Charms (Forge 1.20.1)

Rings and charms you wear in **Curios** slots: the **rings** are the active ones (keys, on-hit and on-kill effects) and use **mana**, the **charms** are passive and free (they change your mana, health, damage or armour).

Needs [Curios](https://modrinth.com/mod/curios) (5.4 or newer), [Mana Bar](../mana-bar) and
[Truly Modular](https://modrinth.com/mod/modular-item-api) (Modular Item API 1.1.49 or newer).

- Everything is in the **Mana Charms** creative tab.
- Players get **5 ring slots** and **3 charm slots** (`data/manacharms/curios/slots/ring.json` and `charm.json`; a
  datapack can change the sizes). Rings only go in ring slots, charms only in charm slots.
- You can only wear **one of each**.
- Keys (C, V, Z and X) can be changed in Options > Controls > Key Binds > Mana Charms. A ring's tooltip shows the key it's bound to.
- With too little mana you get "Not enough mana" and nothing happens.

## Building rings and charms

Every ring and charm is a **Truly Modular** item, built at the Truly Modular workbench (pick **Ring** or **Charm** in
its list of new items):

- A **ring** is a **band** and a **stone**. A **charm** is a **necklace** and a **stone**.
- The **stone** decides the effect (table below). The better effects use rarer stones.
- The **band** (or necklace) decides how strong it is. It adds to the power that Charm Leveling gives:
  power = (1 + band bonus) x level power.

| Band / necklace | Bonus |
|---|---|
| Copper | +0% |
| Iron | +10% |
| Gold | +20% |
| Diamond | +35% |
| Netherite | +50% |

- **One of each** means one of each *effect*: a gold Dash Ring and an iron Dash Ring can't both be worn.
- A ring with no stone (or a stone that isn't in the config) can be worn but does nothing; its tooltip says so.
- The tooltip shows the effect, the band ("Gold band"), and "Power +N%".
- Old rings and charms (the one-item-per-effect ones from 1.x) turn into iron-band modular ones the first time they
  are in a player's inventory or a Curios slot. Their Charm Leveling level is kept.
- `/manacharms give <players> <effect> [band]` gives a finished one (op only), e.g. `/manacharms give @s bolt gold`.
- Loot tables: put `manacharms:ring` or `manacharms:charm` in the pool and add the function
  `{"function": "manacharms:set_charm", "effects": ["dash"]}`. `effects` is a list to pick from at random, or
  `"random_ring"` / `"random_charm"`. The band is random: copper 40, iron 40, gold 15, diamond 4, netherite 1
  (change it with `"bands": {"copper": 40, ...}`).

## Rings and charms

| Item | Effect | Stone | Slot | What it does | Default cost |
|---|---|---|---|---|---|
| Dash Ring | `dash` | Feather | ring | Press **C** to dash where you're moving (WASD), about 5-6 blocks. 0.5 s cooldown. | 25 |
| Shockwave Ring | `shockwave` | Gunpowder | ring | Press **V** to knock back and hurt (2 hearts) every mob within 5 blocks. 3 s cooldown. | 40 |
| Seeker Ring | `seeker` | Lapis lazuli | ring | Press **Z**: mobs and chests/barrels within 12 blocks are outlined through walls for 8 s. 10 s cooldown. | 30 |
| Bloodthirst Ring | `bloodthirst` | Redstone | ring | Each kill gives you 10 mana. | - |
| Mending Ring | `mending` | Emerald | ring | Repairs the item in your main hand by 2 durability a second, for 1 mana a point, only while your mana is above half. | - |
| Ember Ring | `ember` | Coal | ring | Your melee hits set mobs on fire for 4 s. | 4 a hit |
| Frost Ring | `frost` | Quartz | ring | Your melee hits give Slowness II for 3 s. | 4 a hit |
| Vampire Ring | `vampire` | Crying obsidian | ring | Your melee hits heal you for 15% of the damage dealt. | 3 a hit |
| Thorns Ring | `thorns` | Flint | ring | A mob that hits you takes 3 damage back. | 5 a hit |
| Last Stand Ring | `last_stand` | Nether star | ring | When a hit leaves you below 30% health: Resistance II and Regeneration II for 5 s. Then not again for 30 s. | 40 |
| Bolt Ring | `bolt` | Blaze rod | ring | Press **X** to shoot a magic bolt at what you're looking at (up to 24 blocks): 6 damage to the first mob hit. 3 s cooldown. | 30 |
| Mana Crystal | `mana_crystal` | Amethyst shard | charm | +50 max mana. | - |
| Flowing Charm | `flowing` | Magma cream | charm | +50% mana regeneration. | - |
| Glass Charm | `glass` | Glass | charm | Doubles max mana, halves max health. | - |
| Strength Charm | `strength` | Bone | charm | +2 attack damage. | - |
| Vitality Charm | `vitality` | Golden apple | charm | +4 max health (2 hearts). | - |
| Guardian Charm | `guardian` | Leather | charm | +3 armour, +1 armour toughness. | - |
| Marksman Charm | `marksman` | String | charm | Arrows and anything else you shoot or throw (tridents, thrown weapons) do 25% more damage. | - |
| Berserker Charm | `berserker` | Netherite scrap | charm | +40% attack damage (weapon included), −4 max health. | - |

"Melee hit" means you hit the mob yourself: arrows, ring damage and the other mobs a sweep catches don't set off Ember, Frost or Vampire, and neither does a hit a shield blocks. Vampire only counts the health the mob had left. With too
little mana for an on-hit ring the hit still lands, the ring just does nothing (and says nothing). Thorns and Bolt
deal magic damage, like Shockwave, so they never set off Thorns themselves.

The stones can be changed in the server config (`[modular] stones`, e.g. `"dash=minecraft:feather"`), and the band
bonuses too (`[modular] bandBonus`, e.g. `"gold=0.2"`). A stone must be an item with a Truly Modular material.

The passive charms use Mana Bar's attributes (`manabar:max_mana`, `manabar:mana_regen`) and `generic.max_health`,
and stack: Mana Crystal + Glass Charm is (100 + 50) x 2 = 300 max mana.

The Seeker Ring outlines containers with a small glowing glass block inside each one (a chest's own model can't be
outlined). They are removed when the time runs out, and any left over after a crash are removed when the world loads.

## Server config

`serverconfig/manacharms-server.toml` in the world folder (copy it to `defaultconfigs` to use it for new worlds).
Every number above is in it, in a section per charm:

- `[dash]` `dashCost`, `dashCooldownTicks`, `dashStrength`, `dashLift`, `dashInAir`, `dashInvulnerableTicks`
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
  is used: Bolt, Shockwave and Thorns damage, Dash strength, Seeker radius, Ember/Frost/Last Stand duration,
  Vampire share, Bloodthirst mana, Mending rate, Marksman bonus and each charm's bonus. Raise `setPower` (1 = as
  configured) to make that item stronger, e.g. by its level ([Charm Leveling](../charm-leveling) does). Mana costs,
  cooldowns and the Glass and Berserker downsides don't change. The tooltip shows "Power +N%" above 100%.
- `com.manacharms.api.CharmUsedEvent` is posted on the server after a ring works: a dash, shockwave, seek, bolt
  or Last Stand.
- Rings don't work while Endless Generation has you downed (entity tag `endlessgeneration_downed`).
