# Combat rings and charms (Mana Charms 1.3.0) — design

Approved by the user on 2026-12-13 ("Yh that looks great, defo include bezerker and can u also increase the number
of charm slots to 3").

## Why

The pack's rings and charms are mostly utility (dash, leap, seeker, mending, mana). The user wants combat ones:
damage, health, defence, so a ring/charm loadout changes how fights go.

## What

Same split the mod already uses: **charms** are passive, free, and change stats; **rings** act on a key or on a hit and
usually cost mana. **Charm slots go from 2 to 3.** Rings stay at 5. One of each, as now.

Charms (passive, free):

| Item | Id | Effect (default) |
|---|---|---|
| Strength Charm | `strength_charm` | +2 attack damage |
| Vitality Charm | `vitality_charm` | +4 max health |
| Guardian Charm | `guardian_charm` | +3 armour, +1 armour toughness |
| Marksman Charm | `marksman_charm` | arrows you shoot do +25% damage |
| Berserker Charm | `berserker_charm` | +40% attack damage, −4 max health |

Rings (mana):

| Item | Id | Effect (default) | Mana |
|---|---|---|---|
| Ember Ring | `ember_ring` | your melee hits set the target on fire for 4 s | 4 per hit |
| Frost Ring | `frost_ring` | your melee hits give Slowness II for 3 s | 4 per hit |
| Vampire Ring | `vampire_ring` | heals 15% of the melee damage dealt | 3 per hit |
| Thorns Ring | `thorns_ring` | a mob that hits you takes 3 damage | 5 per hit |
| Last Stand Ring | `last_stand_ring` | below 30% health: Resistance II + Regeneration II for 5 s; 30 s cooldown | 40 |
| Bolt Ring | `bolt_ring` | press **X**: a bolt flies straight ahead, 6 damage to the first mob hit; 3 s cooldown | 30 |

Rules:
- Not enough mana for an on-hit ring: the hit still happens, the ring's extra just doesn't.
- "Melee hit" = the damage's direct entity is the player (so arrows and ring damage don't trigger Ember/Frost/Vampire).
- Thorns and Bolt deal `indirectMagic(player, player)` damage, like the Shockwave Ring, so Dungeon Skills' Wizard
  levels from them. Thorns doesn't trigger on its own damage or on damage with no attacking mob.
- Last Stand checks after damage is taken; it doesn't fire if the hit kills you.
- Every number above is a server config value, one section per item, same style as the existing ones.
- Creative mode: rings cost nothing, as now.

Loot: all 11 go into the example dungeon's existing charm pools (armory, vault, boss chests and the vindicator drop),
with the same weight and quality as the current ones. `test_loot.py`'s `CHARMS` set grows to match.

## Non-goals

No changes to Mana Bar, the ring slot count, or the existing nine items. No new crafting recipes (loot only, like now).

## Approaches

1. **Attribute modifiers for charms + Forge events for rings (picked).** Charms use the existing `charm(...)` helper with
   attribute modifiers (Strength, Vitality, Guardian, Berserker). Marksman has no vanilla attribute, so it multiplies
   arrow damage in `LivingHurtEvent`. Rings hook `LivingHurtEvent`/`LivingDamageEvent`; Bolt is a key + packet like
   Shockwave. Fits the mod as it is.
2. A new "combat stats" attribute set: more general, but needs a new attribute registry and touches Mana Bar. Too much.
3. Mixins into damage code: not needed for any of these effects.

## Left to the builder

Textures (16×16, matching the existing style), bolt visuals (particles along a raycast are enough; no entity needed),
exact rarities, tooltip wording.
