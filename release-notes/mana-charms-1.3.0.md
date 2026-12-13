# Mana Charms 1.3.0

Combat rings and charms, and a third charm slot.

**Charms** (passive, free):
- **Strength Charm**: +2 attack damage.
- **Vitality Charm**: +2 hearts of max health.
- **Guardian Charm**: +3 armour and +1 armour toughness.
- **Marksman Charm**: arrows and anything else you shoot or throw (tridents, thrown weapons) do 25% more damage.
- **Berserker Charm**: +40% attack damage, but 2 fewer hearts of max health.

**Rings** (use mana):
- **Ember Ring**: your melee hits set mobs on fire for 4 seconds. 4 mana a hit.
- **Frost Ring**: your melee hits give Slowness II for 3 seconds. 4 mana a hit.
- **Vampire Ring**: your melee hits heal you for 15% of the damage. 3 mana a hit.
- **Thorns Ring**: mobs that hit you take 3 damage back. 5 mana each time.
- **Last Stand Ring**: when a hit leaves you below 30% health, Resistance II and Regeneration II for 5 seconds; then
  not again for 30 seconds. 40 mana.
- **Bolt Ring**: press **X** to shoot a magic bolt at what you're looking at, 6 damage. 30 mana, 3 second cooldown.

Players now have **3 charm slots** (was 2). Ember, Frost and Vampire only work on the mob you swing at (not the others
a sweep catches) and not on a hit a shield blocks; Vampire only counts the health the mob had left. With too little
mana an on-hit ring just doesn't do its extra; the hit still lands. Thorns and Bolt damage counts as magic (Dungeon Skills' Wizard levels from it). Every number is in the
server config. Ring cooldowns now also work in a brand-new world's first seconds. Needs Curios and Mana Bar. Forge 1.20.1.
