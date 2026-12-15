# Mana Charms 2.0.0

**Rings and charms are now Truly Modular items.** Build them at the Truly Modular workbench:

- A **ring** is a **band** and a **stone**; a **charm** is a **necklace** and a **stone**.
- The **stone** picks the effect (feather = Dash, gunpowder = Shockwave, blaze rod = Bolt, nether star = Last Stand, ...). Better effects use rarer stones. The full table is in the README.
- The **band** (or necklace) makes it stronger: copper +0%, iron +10%, gold +20%, diamond +35%, netherite +50%. This multiplies with Charm Leveling's level bonus.
- **Still one of each effect**: a gold Dash Ring and an iron Dash Ring can't both be worn.
- Rings and charms still go in Curios ring and charm slots, and still level up with Charm Leveling.
- The tooltip shows the effect, the band and "Power +N%". A ring with no stone can be worn but does nothing.
- **Old rings and charms turn into iron-band modular ones** when they're in a player's inventory or Curios slot, and keep their level. Ones stored in Deep Pockets turn over when taken out.
- New: `/manacharms give <players> <effect> [band]` (ops), and the loot function `manacharms:set_charm` for datapacks.

Needs **Truly Modular** (Modular Item API 1.1.49+) now. Use Charm Leveling 1.1.0, Base Shop 1.0.1 and example dungeon 1.0.35 with this version.

No new world needed: just update the mod on the server and every player.

Forge 1.20.1.
