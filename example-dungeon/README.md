# Endless Generation example dungeon

An example dungeon for Endless Generation 1.7.0+ (Forge 1.20.1), as KubeJS data files, and a template world for Forced Template World.

## What's in it

### `kubejs/`: the dungeon

Needs [KubeJS](https://modrinth.com/mod/kubejs) (Forge 1.20.1). Unzip `example-dungeon-kubejs.zip` into the instance folder (next to `mods` and `config`): the files go into `kubejs/data/`, which KubeJS loads like a datapack in every world, so nothing goes in the world's `datapacks` folder.

It also changes the **title screen background** to the inside of the mine, with a zombie miner and a skeleton looking at you (`kubejs/assets/minecraft/textures/gui/title/background/panorama_0.png` to `panorama_5.png`). Delete those six files to get Minecraft's own background back; a resource pack with its own panorama also wins over them.

Rooms replace Endless Generation's built-in placeholder rooms (same file names) and add new ones. Deeper floors get extra rooms on top of the ones before: the floor in the table is the first floor a room can turn up on (`f2` ... `f10` in the file name; needs Endless Generation 1.7.0, older versions use them on every floor). A few early rooms stop after floor 8 to make room for the deep ones (`to8` in the file name; needs Endless Generation 1.21.0, older versions keep them on every floor).

| Room | From floor | Mobs | Chests |
|---|---|---|---|
| `start_hub` | 1 | none | starter chest |
| `corridor_straight`, `_corner`, `_t`, `_cross` | 1 | sometimes a zombie or a spider, rarely a creeper | none |
| `room_hall` (2 chunks) | 1 | 2 zombies, skeleton, husk, sometimes a spider or a creeper | 2 supply chests |
| `room_armory` | 1 | zombie, sometimes a vindicator or a creeper | 2 armory chests, smithing table, grindstone |
| `room_mine` | 1 | zombie with a pickaxe or shovel, sometimes a skeleton, a spider or a creeper | ore chest in a nook; a narrow, low tunnel (2 wide, 3 high) through deepslate, its walls and ceiling one layer of stone with 21 ores in it, quick to mine |
| `room_to8_crypt` | 1 to 8 | 2 skeletons, sometimes a zombie or a spider | supply chest |
| `loot_vault` | 1 | 2 armed and armoured guards | vault chest, 2 ore barrels |
| `rest_campfire` | 1 | none | food barrel, and a Deep Pockets **strongbox**: click it and everyone in your party gets their Temporary moved to Safe (then it's gone) |
| `boss_arena` (2×2 chunks, 8 tall) | 1 | the floor's boss (a wither). You get in by standing on the gold pad in front of its walled-up doorway (Endless Generation 1.13.0+). The ceiling is low enough that it stays in sword reach. Invisible light blocks keep the whole arena bright | none. Has a second doorway, opposite the first, that stays bricked up until the boss is dead and then opens into the exit room |
| `loot_challenge` | 1 (as rare as a vault) | none until you step on the pressure plate in the middle: then 3 waves of mobs (3, 4, 5) | when the last wave dies the lodestone turns into a **challenge chest** (`chests/challenge`: diamonds, emeralds, netherite scrap, books, sometimes an upgrade template, 40% ring or charm). With Deep Pockets 1.6.0+ and Endless Generation 1.17.0+ it's a green **safe chest**: its loot goes straight to Safe, and everyone in the party gets their own copy. Once per room; walk away and it's called off (Endless Generation 1.16.0+) |
| `loot_f3_nether` (2×2 chunks) | 3 (as rare as a vault) | 2-3 wither skeletons, 2 magma cubes, sometimes a zombified piglin, and a **blaze spawner** on a platform in a fenced lava moat (break it to stop the blazes) | nether chest (`chests/nether`: blaze rods, quartz, gold, magma blocks, rarely netherite scrap, 30% ring or charm) |
| `exit_portal` | 1 | none; built with the boss arena, behind its second doorway, which opens when the boss dies | boss chest, crying obsidian way down in a gilded ring, and crafting stations along the side walls: crafting table, furnace, blast furnace, smoker, Truly Modular's modular workbench, anvil, smithing table, grindstone |
| `room_library` | 1 | zombie, skeleton, sometimes a spider | library chest (paper, books, sometimes an enchanted book), bookshelves, lecterns |
| `room_barracks` (2 chunks) | 1 | 2 zombies, skeleton, sometimes a vindicator, a creeper or a spider | armory chest, 2 supply barrels, bunks |
| `room_f2_cistern` | 2 | 2 drowned, sometimes a spider | supply chest; a walkway over a shallow pool |
| `corridor_f2_webs`, `corridor_f2_webs_t` | 2 | a spider and cave spiders, in cobwebs | none |
| `room_f3_forge` | 3 | wither skeleton, blaze, zombie, sometimes a creeper | armory chest, ore barrel, blast furnaces, lava cauldrons, anvil, smithing table |
| `room_f3_prison` | 3 | vindicator, zombie villager, skeleton, spider | supply chest in a cell |
| `room_f4_sculk` (2 chunks) | 4 | zombie, stray, wither skeleton, creeper, spiders | armory chest, supply chest; sculk sensors but no shriekers, so no warden |
| `loot_f4_obsidian` | 4 | wither skeleton and vindicator guards, sometimes an evoker | 2 vault chests, 2 ore barrels |
| `room_to8_storeroom` | 1 to 8 | 2 drowned, sometimes a zombie or a spider | 2 supply barrels, supply chest; rows of barrels standing in water, a walkway down the middle |
| `corridor_collapsed` | 1 | sometimes a zombie miner, a skeleton or a spider | none; rubble a block high to climb over |
| `corridor_arrow_trap` | 1 | sometimes a skeleton | none; two tripwires that fire arrows from the walls (16 per dispenser) |
| `room_shrine` | 1 | witch, skeleton, sometimes a zombie | library chest on a quartz dais with candles |
| `room_kitchen` | 1 | zombie villager, husk, sometimes a zombie | supply chest, 2 food barrels, smokers, furnace, campfire, cauldron |
| `room_f5_mushroom_cave` (2 chunks, 9 tall) | 5 | 2 witches, spiders and cave spiders, zombie, creeper | supply chest, ore barrel; giant mushrooms on mycelium |
| `room_f5_ice_crypt` | 5 | 3 strays, sometimes a zombie | supply chest, armory chest; slippery ice and powder snow you sink into |
| `room_f6_lava_bridge` (2 chunks) | 6 | 2 blazes, magma cube, 2 wither skeletons | armory chest, ore barrel on an island; slab bridges over a half-block-deep lava floor |
| `room_f7_bastion` (2 chunks, 9 tall) | 7 | 2 piglin brutes, 2 piglins, a hoglin (none of them zombify), sometimes a wither skeleton | nether chest, armory chest on a dais |
| `room_f7_archive` (2 chunks, 9 tall) | 7 | 2 vindicators, evoker, illusioner | 2 library chests, vault chest; bookshelves on sculk, no shriekers |
| `room_f10_end_ruin` (2×2 chunks, 9 tall) | 10 | 2 endermen, 2 shulkers, endermites | vault chest on an obsidian platform, supply chest, 2 ore barrels |
| `loot_f10_treasury` | 10 (as rare as a vault) | piglin brute, wither skeleton and vindicator guards, sometimes an evoker | **treasury chest** (`chests/treasury`: diamonds, netherite, upgrade templates, totems, high-level books, 1-2 rings or charms with mostly gold, diamond or netherite bands), 2 ore barrels |

- **Mobs**: most mobs only turn up some of the time, and none appear in the rooms next to the start room. Each one rolls its equipment from a loot table when the room is built, so some carry a weapon and some don't. A weapon or armour piece has a 30% chance to drop (50% from vault guards) when you kill the mob, and it comes out damaged, so you can repair it in an anvil.
- **Spiders and creepers** turn up all over the dungeon, so there's string for bows. A creeper's blast only breaks blocks players can break too (with Locked Blocks: the mine's stone and ore), so it can't blow holes in the dungeon.
- **Mob drops**: no junk. Rotten flesh, carrots and potatoes, spider eyes and wither skeleton skulls are gone; the rest of the vanilla drops stay. Every mob killed by a player also has a 10% chance of a **bonus drop**: iron, gold, an emerald or a diamond, about 2% an enchanted book, 1.5% a ring or charm and 1% crying obsidian. Mobs from a spawner (the nether room's blazes) and challenge-wave mobs never give a bonus. Vindicators also keep their emerald, 5% book and ~8% ring or charm. These tables replace the vanilla ones (`data/minecraft/loot_tables/entities/`), so they apply everywhere in the world.
- **Chest loot** is mostly weapon materials: raw ores, ingots, sticks, leather, string, with diamonds and netherite scrap in the vault. **Crying obsidian** (for the Waystone): 25% of vault chests have 1-2, ore chests and barrels 8%, armory chests 6%, and every boss chest 1-2. All vanilla items, so they work with Truly Modular, Tetra or plain crafting.
- **Rings and charms** (Mana Charms): about 55% of vault chests, 69% of boss chests, 40% of challenge chests, 30% of armory and nether chests, 15% of library chests and 12% of supply chests have one of the nineteen, each as likely as the others. They are Mana Charms 2.0.0 modular rings and charms (`manacharms:set_charm`) with a random band: copper 40, iron 40, gold 15, diamond 4, netherite 1 in 100. Library and supply chests also have the stones to build your own (amethyst shards, glass, quartz, redstone, lapis).
- **Seeker's Circlet** (Endless Generation Map 1.4.0+, which adds it): 10% of vault chests and 15% of challenge chests. Worn in the helmet slot it shows the boss room on the map, but gives no armour
- **Boss chest**: once a floor's boss is dead, the far doorway of the boss arena opens into the exit room
  (`exit_portal`), with the crying obsidian way down in the middle and a **boss chest** (`chests/boss`): 4-6 rolls of
  diamonds, emeralds, gold and iron blocks, netherite scrap, ancient debris, golden apples and bottles o' enchanting,
  a high-level enchanted book, crying obsidian, a 69% chance of a ring or charm and a 30% chance of a **netherite
  upgrade smithing template** (vault chests have one now and then too). Truly Modular armour can't be upgraded to
  netherite at its workbench, so the template is the way to do it at a smithing table.
- **Better loot deeper down**: Endless Generation 1.11.0 gives players +1 Luck per floor after the first, and the
  chest tables use it: diamonds, emeralds, gold, netherite, better weapons, books, charms and templates come up more
  often the deeper you are, and cobblestone, stone swords and coal less often.
- **No torches to find**, since they can't be placed in the dungeon: no chest, mob or starting kit gives them. You can
  still craft them.
- **Enchanted books in chests**: armoury chests have a 25% chance of one, supply and rest chests 10%. The vault always has a high-level book, and sometimes a second; boss and challenge chests can have one too. A high-level book (`books/high_level.json`) is one useful enchantment at its maximum level (Sharpness V, Protection IV, Mending and so on).
- **No useless enchantments**: no book, from a chest or a mob, ever has Lure, Luck of the Sea, Impaling, Riptide, Loyalty, Channeling, Respiration, Aqua Affinity, Depth Strider, Frost Walker or a curse.
- **The mine** uses a room processor list (`worldgen/processor_list/rooms/room_mine.json`) that turns its 21 purple wool spots (about 1 in 3 of the tunnel's mineable blocks) into ore: iron 30%, gold 20%, coal and copper 15% each, diamond and emerald 10% each. With Deep Pockets 1.7.0+ everything you mine in a run is Safe, ore included.
- **With Locked Blocks**, the files make plain stone breakable and spawners breakable (`data/lockedblocks/tags/blocks/breakable.json`; ores are breakable already). Players mine the tunnel's stone walls and ceiling for ores, but behind them is deepslate, which stays locked, so they can't dig out. No other room uses plain stone.

```
kubejs/data/
├── endlessgeneration/
│   ├── structures/rooms/*.nbt                 rooms
│   └── worldgen/processor_list/rooms/room_mine.json
├── lockedblocks/tags/blocks/breakable.json  stone (for Locked Blocks)
├── minecraft/loot_tables/entities/          mob drops: junk removed, bonus drops
└── exampledungeon/loot_tables/
    ├── chests/     start, supplies, ores, armory, vault, rest, library, boss, challenge, nether
    └── equipment/  melee, miner, ranged, axe, guard   (what mobs hold)
```

### `template/forcedtemplateworld.zip`: the base

A void world with a small base at 0 100 0: crafting tables, Truly Modular workbench, enchanting table, anvil, smithing table, grindstone, furnaces, blast furnaces. The start pad is a crying obsidian doorway marked **ENTER**, a few blocks west of spawn: walk into it to start a run (a command block under it runs `start-dungeon`).

- The dungeon isn't inside it: it comes from the KubeJS files, in every world.
- Survival (also the default game mode for anyone joining), Normal difficulty, cheats off (new worlds are called "Survival").
- Always night (midnight) with clear weather (`doDaylightCycle false`, `doWeatherCycle false`), so there's no bed. Phantoms are off (`doInsomnia false`).
- No mobs spawn on their own (`doMobSpawning false`, and no wandering traders or pillager patrols). The game rules count in
  the dungeon too, but that's fine: its mobs are put in each room when the room is built, not spawned naturally.
- Pair it with Sturdy Anvils so the anvil never wears out.
- Put it in the instance's `config` folder. Forced Template World then copies it for every new world.

The Truly Modular workbench is a block from that mod. Without Truly Modular installed it's just missing from the base.
The same goes for the [Base Shop](../base-shop) counter, four blocks south of spawn (1.0.32+).

## Changing it

- **Loot and equipment**: edit the JSON files. `/reload` picks up loot table changes.
- **Rooms**: `tools/make_rooms.py` writes all the room files. Edit it and run `python3 tools/make_rooms.py` (no extra Python packages needed). Or load a room in game with a structure block, change it and save it again; see the Endless Generation README.
- **Rooms for deeper floors**: put `f` and the floor number after the type in the file name (`room_f3_forge`). In `make_rooms.py` that's just the name passed to `save`.
- **Library chests** (`chests/library.json`): paper, books, feathers, sometimes an enchanted book (no ink sacs or candles).
- **Mob settings** live in each mob's data: `ForgeData:{endlessgeneration:{chance, min_depth, equipment, drop_chance}}`. See "Mobs" in the Endless Generation README.

After changing the files, copy the `kubejs` folder into the instance folder. Loot table changes need `/reload`; room and processor list changes need the world to be reopened.

## Starter kit

`config/serilum/starterkit/kits/Default.txt` is a kit for the
[Starter Kit](https://modrinth.com/mod/starter-kit) mod (needs
[Collective](https://modrinth.com/mod/collective)). Every new player gets, once, on first join:

- leather boots, 16 bread, 8 steak
- 16 oak planks, 16 sticks, 4 iron ingots (for the work benches)
- hotbar slots 1 and 2 are left empty: picking a class and subclass with Dungeon Skills (1.2.0 or newer) fills them.
  Tank gets an iron longsword, Rogue an iron knife; Bulwark a shield (off hand), Archer a bow and arrows, Shadow an
  iron-band Dash Ring and Wizard an iron-band Shockwave Ring (both worn straight away). These are the `dungeonskills:give_item` rewards on
  the permanent tree, in `tools/make_skills.py` (`PICK_GIFTS`).
- Starter Kit can also fill Curios slots, with lines like `'curios:ring:0' : '{Count:1b,id:"manacharms:dash_ring"}',`
  in the kit file (`curios:<slot>:<index>`). The old item ids still work: they turn into iron-band modular rings once worn.

Copy the `serilum` folder into your instance's `config` folder (replace Starter Kit's own
`Default.txt` if it already made one). Each line is a slot: `head`, `chest`, `legs`, `feet`,
`offhand`, then `0`-`8` for the hotbar and `9`-`35` for the rest of the inventory. Easiest way to
change it: hold the items you want in game and run `/starterkit set default` (needs cheats).


## Mob info (TES)

`config/tslatentitystatus-common.toml` is a config for
[TslatEntityStatus (TES)](https://modrinth.com/mod/tslatentitystatus). With it, every mob within 24 blocks shows its
name and a health bar with numbers above its head, even before it's been hit. TES's own default is to show this
only for mobs that are already damaged. TES's info box (for the mob you're looking at) stays in the top left, so it
doesn't cover the Endless Generation Map minimap (top right since Map 1.2.0).

Add **Endless Generation Mob Info** too and dungeon mobs get a line under their health bar: `Floor 3`, or
`☠ Boss · Floor 3` in red for a floor's boss.

Copy the file into your instance's `config` folder, replacing the one TES made. The settings are under
`["In-World Bars Settings"]` (`inWorldHudActivation`, `inWorldHUDActivationDistance`, `inWorldBarsRenderType`,
`inWorldHudEntityName`) and `hudRenderPosition`.
