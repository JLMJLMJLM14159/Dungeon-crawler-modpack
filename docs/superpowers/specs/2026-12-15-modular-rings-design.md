# Modular rings and charms (Truly Modular compat) — design

Status: approved in conversation 2026-12-15. This document writes it down.

## Why

Rings and charms should feel like gear you build and upgrade, the way Truly Modular weapons are. A ring is a **band**
(its material scales how strong the ring is) and a **stone** (its material picks the effect; better effects need rarer
stones). A charm is a **necklace** (scales) and a **stone** (effect). Everything the player can already do with rings
and charms keeps working: Curios slots, "only one of each", Lukas' Weapon Leveling via Charm Leveling.

## Goals

- Two Truly Modular items: **Ring** (band + stone) and **Charm** (necklace + stone), built at the Modular Workbench
  (and so with Workbench Steps and Personal Workbench).
- The stone's material decides the effect, from the table below. The band's or necklace's material gives a power
  bonus that stacks with Charm Leveling's level bonus.
- **Only one of each effect** can be worn: two rings with the same stone can't both be worn, whatever their bands.
- Worn in Curios `ring` / `charm` slots as now. Level with Weapon Leveling as now.
- Chests still drop **finished** rings and charms, with a random band (usually copper or iron, rarely diamond).
- Every old ring or charm a player already owns turns into the matching modular one (iron band) the first time it's
  loaded. Nothing is lost.
- Tooltip shows the effect, the band and the power, e.g. "Bolt Ring", "Gold band", "Power +20%".
- No new world needed.

## Non-goals

- No new effects; the 19 existing ones (11 rings, 8 charms) keep their behaviour and config.
- Mana costs, cooldowns and the Glass and Berserker downsides do not scale with the band (same rule as leveling).
- No rendering of rings/charms on the player model (there is none today).
- Competitive mode is separate work.

## Anti-goals

- A player loses a ring they had, or ends up with an item that does nothing.
- Two different bands let someone wear the same effect twice.
- A stone that can't be found or bought anywhere in the pack.

## Approach

Considered:
1. **Modular items inside Mana Charms (chosen).** Mana Charms registers the two modular items and reads the stone to
   find the effect. Every effect check moves from "is this item worn" to "is this effect worn". One system; Mana
   Charms then needs Truly Modular (Modular Item API 1.1.49+), which the pack already has.
2. A separate add-on that keeps the old items and adds modular ones beside them. Rejected: two kinds of Dash Ring,
   and the one-of-each rule would have to span both.
3. Fake modularity (crafting recipes that combine items, NBT bonus). Rejected: not what was asked; no workbench.

## How it works (decided)

### Items and parts
- Items `manacharms:ring` and `manacharms:charm`: Truly Modular items (implement `ModularItem`, registered in Modular
  Item API's modular item registry) that are also Curios items (`ICurioItem`). Max stack 1.
- Root modules `manacharms_ring_band` and `manacharms_charm_necklace` (data, `itemId` pointing at the item) with one
  slot each for the stone module `manacharms_ring_stone` / `manacharms_charm_stone`. Create options "Ring" and
  "Charm" in the workbench's new-item list.
- Band/necklace materials: Truly Modular's existing metals plus diamond. Stone materials: new Modular Item API
  materials defined by Mana Charms (`data/miapi/materials/manacharms/...`), one per stone item, each in a group only
  the stone modules accept, with a colour so the stone is tinted.
- The effect is looked up from the stone module's material key. A ring with no stone, or an unknown stone, has no
  effect and says so in its tooltip.

### Power
- Band bonus (my call, adjustable in config `bandBonus`): copper +0%, iron +10%, gold +20%, diamond +35%,
  netherite +50%. Same for necklaces.
- Power = band bonus × Charm Leveling's power (the existing `CharmPowerEvent` multiplier). Shown as one
  "Power +N%" line.

### Stones (my call, adjustable in config `stones`)

Rings:

| Effect | Stone | Tier |
|---|---|---|
| Dash | feather | common |
| Shockwave | gunpowder | common |
| Thorns | flint | common |
| Ember | coal | common |
| Frost | nether quartz | uncommon |
| Seeker | lapis lazuli | uncommon |
| Bloodthirst | redstone | uncommon |
| Mending | emerald | uncommon |
| Bolt | blaze rod | rare |
| Vampire | crying obsidian | rare |
| Last Stand | nether star | very rare |

Charms:

| Effect | Stone | Tier |
|---|---|---|
| Strength | bone | common |
| Guardian | leather | common |
| Marksman | string | common |
| Flowing | magma cream | uncommon |
| Mana Crystal | amethyst shard | uncommon |
| Glass | glass | uncommon |
| Vitality | golden apple | rare |
| Berserker | netherite scrap | rare |

Amethyst shards and glass are not in dungeon loot today; the example dungeon adds them (library and supply chests).
Quartz, redstone and lapis become a little more common in ore/supply chests.

### One of each
- `canEquip` refuses a ring or charm whose effect is already worn in another slot (any band). Equipping by
  right-click, shift-click or the Curios screen all go through it.
- Effect code asks "is effect X worn, and which stack" (`Charms.wears(entity, Effect)`,
  `Charms.worn(entity, Effect)`), replacing the per-item checks.

### Old items
- The 19 old item ids stay registered (hidden from creative, no recipes) so old worlds load. When one is ticked in an
  inventory or Curios slot, it is replaced in place by the modular ring/charm with the same effect and an iron band,
  keeping its Weapon Leveling level and XP (copied NBT).

### Leveling (Charm Leveling 1.1.0)
- Levelable items become `manacharms:ring` and `manacharms:charm`. The per-item XP share config
  (`manacharms:dash_ring=0.01`) becomes per-effect (`dash=0.01`); old entries are read by mapping the old item id to
  its effect.

### Loot and starter gear (example dungeon)
- Every loot entry for an old ring/charm becomes a Mana Charms loot function `manacharms:set_charm` with the effect
  (or `random` from a list) and a band chosen by weight: copper 40, iron 40, gold 15, diamond 4, netherite 1.
- Dungeon Skills starter gear uses `give_item` with `miapi_modules` (already supported): Shadow gets an iron-band Dash
  Ring, Wizard an iron-band Shockwave Ring.
- `/manacharms give <player> <effect> [band]` for admins and tests.

### Selling
- Base Shop prices Truly Modular items from their parts, so a ring sells for its band + stone. The old ring entries
  in Base Shop's price file are dropped.

## Releases

- Mana Charms 2.0.0 (needs Modular Item API 1.1.49+), Charm Leveling 1.1.0, example dungeon (loot, skill trees,
  amethyst/glass), Base Shop price file update if needed. Install on server and client. No new world.

## Left to the builder

- Module textures and models (band and stone sprites, palette-tinted by material) and workbench icons.
- Exact Java hooks for converting old items, provided the rules above hold.
- How the stone material list is generated (hand-written JSON or generated at build), as long as config overrides work.
