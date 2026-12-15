# Charm Leveling (Forge 1.20.1)

[Mana Charms](../mana-charms)' rings and charms level up with [Lukas' Weapon Leveling](https://modrinth.com/mod/weapon-leveling),
the same way weapons do: the level and XP show in the tooltip, and you get Weapon Leveling's level-up toast.

Needs Mana Charms 2.0.0 or newer, Weapon Leveling 3.2 or newer (and its Architectury) and Curios.

- **XP**: every ring and charm you're wearing gets XP when you kill something, as much as Weapon Leveling gives a
  weapon for that mob (10 for most monsters, 100 for bosses; `killXpFallback` for anything not listed). A ring also
  gets `useXp` (1) each time it works: a dash, shockwave, seek, bolt or Last Stand.
- **Levels**: Weapon Leveling's linear curve, up to level **50**.
- **Power**: each level makes the item's main number `powerPerLevel` (2%) stronger, so level 10 is +20%. Dash
  gets 1% a level (`powerPerLevelOverrides`). The tooltip shows "Power +N%". Mana costs, cooldowns and the
  Glass and Berserker downsides don't change.
- **Bands**: the ring's band (or charm's necklace) multiplies this: power = (1 + band bonus) x level power, so an
  iron-band ring at level 10 is 1.1 x 1.2 = +32%.

| Item | What gets stronger |
|---|---|
| Dash Ring | how far |
| Shockwave, Bolt, Thorns Ring | damage |
| Seeker Ring | radius |
| Ember / Frost / Last Stand Ring | how long it lasts |
| Vampire Ring | share of damage healed |
| Bloodthirst Ring | mana per kill |
| Mending Ring | durability repaired per second |
| Charms | their bonus (mana, regen, damage, health, armour, Marksman's projectile bonus) |

## Config

`config/charmleveling-common.toml`: `powerPerLevel`, `powerPerLevelOverrides` (`"effect=share"`, e.g.
`"dash=0.01"`; old item ids like `"manacharms:dash_ring=0.01"` still work), `useXp`,
`killXpFallback`.

Which items level, the curve and the max level are Weapon Leveling data:
`data/charmleveling/levelable_items/ring.json` and `charm.json` (one per item: all rings are `manacharms:ring`; Weapon Leveling needs at least one attribute in each,
so they list `generic.luck`, which rings don't have, so it changes nothing) and the item tag `charmleveling:levelable` (a datapack can override
both, e.g. `"maxLevel"` or `"leveling_function": {"function": "weaponleveling:linear", "slope": 20}`).

## Building

```bash
./gradlew build
```

The jar is in `build/libs`. Mana Charms' jar is in `libs/maven` (copy a newer build there to update it).
