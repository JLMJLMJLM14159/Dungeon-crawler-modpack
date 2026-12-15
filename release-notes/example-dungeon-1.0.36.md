# Example dungeon 1.0.36

**12 new rooms**, so deep runs look and play differently:

- **Every floor:** a flooded storeroom (barrels standing in water), a collapsed corridor (rubble to climb over), an arrow-trap corridor (tripwires fire arrows from the walls), a quartz shrine with a witch, and a kitchen.
- **Floor 5+:** a mushroom cave with giant mushrooms, witches and spiders; an ice crypt with strays and powder snow you sink into. **Floor 6+:** a lava bridge, slab walkways over a lava floor with blazes.
- **Floor 7+:** a bastion hall with piglin brutes, piglins and a hoglin (they don't turn into zombified piglins); a deep-dark archive with vindicators, an evoker and an illusioner.
- **Floor 10+:** an end-stone ruin with endermen and shulkers, and the rare **treasury**: one heavily guarded chest with diamonds, netherite, upgrade templates, totems, high-level books and 1-2 rings or charms that are mostly gold, diamond or netherite.
- The **crypt** and the new storeroom stop appearing after floor 8, to make room for the deep rooms.

Needs Endless Generation 1.21.0 for the crypt and storeroom to stop after floor 8 (older versions keep them on every floor; everything else works). Mana Charms 2.0.0 as before.

No new world needed: replace the server's whole `kubejs` folder with the new one (the crypt's file was renamed, so an old `room_crypt.nbt` left behind would keep it on every floor). The updater does this for you.

Forge 1.20.1.
