# Endless Generation example dungeon

An example dungeon for Endless Generation 1.7.0+ (Forge 1.20.1), as KubeJS data files, and a template world for Forced Template World.

## What's in it

### `kubejs/`: the dungeon

Needs [KubeJS](https://modrinth.com/mod/kubejs) (Forge 1.20.1). Unzip `example-dungeon-kubejs.zip` into the instance folder (next to `mods` and `config`): the files go into `kubejs/data/`, which KubeJS loads like a datapack in every world, so nothing goes in the world's `datapacks` folder.

It also changes the **title screen background** to the inside of the mine, with a zombie miner and a skeleton looking at you (`kubejs/assets/minecraft/textures/gui/title/background/panorama_0.png` to `panorama_5.png`). Delete those six files to get Minecraft's own background back; a resource pack with its own panorama also wins over them.

Rooms replace Endless Generation's built-in placeholder rooms (same file names) and add new ones. Deeper floors get extra rooms on top of the ones before: the floor in the table is the first floor a room can turn up on (`f2`, `f3`, `f4` in the file name; needs Endless Generation 1.7.0, older versions use them on every floor).

| Room | From floor | Mobs | Chests |
|---|---|---|---|
| `start_hub` | 1 | none | starter chest |
| `corridor_straight`, `_corner`, `_t`, `_cross` | 1 | sometimes a zombie or a spider, rarely a creeper | none |
| `room_hall` (2 chunks) | 1 | 2 zombies, skeleton, husk, sometimes a spider or a creeper | 2 supply chests |
| `room_armory` | 1 | zombie, sometimes a vindicator or a creeper | 2 armory chests, smithing table, grindstone |
| `room_mine` | 1 | zombie with a pickaxe or shovel, sometimes a skeleton, a spider or a creeper | ore chest; 3-block-thick walls of stone and random ore inside a deepslate shell |
| `room_crypt` | 1 | 2 skeletons, sometimes a zombie or a spider | supply chest |
| `loot_vault` | 1 | 2 armed and armoured guards | vault chest, 2 ore barrels |
| `rest_campfire` | 1 | none | food barrel |
| `boss_arena` (2×2 chunks, 8 tall) | 1 | the floor's boss (a wither). You get in by standing on the gold pad in front of its walled-up doorway (Endless Generation 1.13.0+). The ceiling is low enough that it stays in sword reach | none. Has a second doorway, opposite the first, that stays bricked up until the boss is dead and then opens into the exit room |
| `exit_portal` | 1 | none; built with the boss arena, behind its second doorway, which opens when the boss dies | boss chest, crying obsidian way down in a gilded ring |
| `room_library` | 1 | zombie, skeleton, sometimes a spider | library chest (paper, books, sometimes an enchanted book), bookshelves, lecterns |
| `room_barracks` (2 chunks) | 1 | 2 zombies, skeleton, sometimes a vindicator, a creeper or a spider | armory chest, 2 supply barrels, bunks |
| `room_f2_cistern` | 2 | 2 drowned, sometimes a spider | supply chest; a walkway over a shallow pool |
| `corridor_f2_webs`, `corridor_f2_webs_t` | 2 | a spider and cave spiders, in cobwebs | none |
| `room_f3_forge` | 3 | wither skeleton, blaze, zombie, sometimes a creeper | armory chest, ore barrel, blast furnaces, lava cauldrons, anvil, smithing table |
| `room_f3_prison` | 3 | vindicator, zombie villager, skeleton, spider | supply chest in a cell |
| `room_f4_sculk` (2 chunks) | 4 | zombie, stray, wither skeleton, creeper, spiders | armory chest, supply chest; sculk sensors but no shriekers, so no warden |
| `loot_f4_obsidian` | 4 | wither skeleton and vindicator guards, sometimes an evoker | 2 vault chests, 2 ore barrels |

- **Mobs**: most mobs only turn up some of the time, and none appear in the rooms next to the start room. Each one rolls its equipment from a loot table when the room is built, so some carry a weapon and some don't. A weapon or armour piece has a 30% chance to drop (50% from vault guards) when you kill the mob, and it comes out damaged, so you can repair it in an anvil.
- **Spiders and creepers** turn up all over the dungeon, so there's string for bows. A creeper's blast only breaks blocks players can break too (with Locked Blocks: the mine's stone and ore), so it can't blow holes in the dungeon.
- **Mob drops**: zombies, husks and skeletons drop their vanilla drops. Vindicators killed by a player drop their usual emerald, and have a 5% chance of a random **enchanted book** (+1% per Looting level) and about an 8% chance of a **ring or charm** (more on deeper floors). The vindicator loot table replaces the vanilla one (`data/minecraft/loot_tables/entities/vindicator.json`), so it applies to vindicators everywhere in the world.
- **Chest loot** is mostly weapon materials: raw ores, ingots, sticks, leather, string, with diamonds and netherite scrap in the vault. **Crying obsidian** (for the Waystone): 25% of vault chests have 1-2, ore chests and barrels 8%, armory chests 6%, and every boss chest 1-2. All vanilla items, so they work with Truly Modular, Tetra or plain crafting.
- **Rings and charms** (Mana Charms): about 55% of vault chests, 16% of armory chests and 69% of boss chests have one
  of the twenty, each as likely as the others.
- **Boss chest**: once a floor's boss is dead, the far doorway of the boss arena opens into the exit room
  (`exit_portal`), with the crying obsidian way down in the middle and a **boss chest** (`chests/boss`): 4-6 rolls of
  diamonds, emeralds, gold and iron blocks, netherite scrap, ancient debris, golden apples and bottles o' enchanting,
  an enchanted book at level 25-30, crying obsidian, a 69% chance of a ring or charm and a 30% chance of a **netherite
  upgrade smithing template** (vault chests have one now and then too). Truly Modular armour can't be upgraded to
  netherite at its workbench, so the template is the way to do it at a smithing table.
- **Better loot deeper down**: Endless Generation 1.11.0 gives players +1 Luck per floor after the first, and the
  chest tables use it: diamonds, emeralds, gold, netherite, better weapons, books, charms and templates come up more
  often the deeper you are, and cobblestone, stone swords and coal less often.
- **No torches to find**, since they can't be placed in the dungeon: no chest, mob or starting kit gives them. You can
  still craft them.
- **Enchanted books in chests**: armoury chests have a 25% chance of one, supply and rest chests 10%. The vault always has one enchanted at level 15-30 (treasure enchantments like Mending included), and sometimes a second at level 25-30.
- **The mine** uses a room processor list (`worldgen/processor_list/rooms/room_mine.json`) that turns the placeholder purple wool into stone or ore: coal, iron, copper, gold, redstone, lapis, sometimes diamond. About 4 in 10 blocks are ore.
- **With Locked Blocks**, the files make plain stone breakable (`data/lockedblocks/tags/blocks/breakable.json`; ores are breakable already). Players can dig through the mine walls to find ores, but the mine's walls and ceiling are deepslate, which stays locked, so they can't dig out. No other room uses plain stone.

```
kubejs/data/
├── endlessgeneration/
│   ├── structures/rooms/*.nbt                 rooms
│   └── worldgen/processor_list/rooms/room_mine.json
├── lockedblocks/tags/blocks/breakable.json  stone (for Locked Blocks)
├── minecraft/loot_tables/entities/          vindicator (emerald, book and charm drops)
└── exampledungeon/loot_tables/
    ├── chests/     start, supplies, ores, armory, vault, rest, library, boss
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

## Changing it

- **Loot and equipment**: edit the JSON files. `/reload` picks up loot table changes.
- **Rooms**: `tools/make_rooms.py` writes all the room files. Edit it and run `python3 tools/make_rooms.py` (no extra Python packages needed). Or load a room in game with a structure block, change it and save it again; see the Endless Generation README.
- **Rooms for deeper floors**: put `f` and the floor number after the type in the file name (`room_f3_forge`). In `make_rooms.py` that's just the name passed to `save`.
- **Library chests** (`chests/library.json`): paper, books, feathers, ink, sometimes an enchanted book.
- **Mob settings** live in each mob's data: `ForgeData:{endlessgeneration:{chance, min_depth, equipment, drop_chance}}`. See "Mobs" in the Endless Generation README.

After changing the files, copy the `kubejs` folder into the instance folder. Loot table changes need `/reload`; room and processor list changes need the world to be reopened.

## Starter kit

`config/serilum/starterkit/kits/Default.txt` is a kit for the
[Starter Kit](https://modrinth.com/mod/starter-kit) mod (needs
[Collective](https://modrinth.com/mod/collective)). Every new player gets, once, on first join:

- leather boots, 16 bread, 8 steak
- 16 oak planks, 16 sticks, 4 iron ingots (for the work benches)
- hotbar slots 1 and 2 are left empty: picking a class and subclass with Dungeon Skills (1.2.0 or newer) fills them.
  Tank gets an iron longsword, Rogue an iron knife; Bulwark a shield (off hand), Archer a bow and arrows, Shadow a
  Dash Ring and Wizard a Shockwave Ring (both worn straight away). These are the `dungeonskills:give_item` rewards on
  the permanent tree, in `tools/make_skills.py` (`PICK_GIFTS`).
- Starter Kit can also fill Curios slots, with lines like `'curios:ring:0' : '{Count:1b,id:"manacharms:dash_ring"}',`
  in the kit file (`curios:<slot>:<index>`).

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
