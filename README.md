# Endless Generation example dungeon

An example datapack for Endless Generation 1.4.0+ (Forge 1.20.1), and a template world for Forced Template World.

## What's in it

### `datapack/`: the dungeon

Rooms replace Endless Generation's built-in placeholder rooms (same file names) and add three new ones.

| Room | Mobs | Chests |
|---|---|---|
| `start_hub` | none | starter chest |
| `corridor_*` (4) | sometimes a zombie | none |
| `room_hall` (2 chunks) | 2 zombies, skeleton, husk | 2 supply chests |
| `room_armory` | zombie, sometimes a vindicator | 2 armory chests, smithing table, grindstone |
| `room_mine` | zombie with a pickaxe or shovel, sometimes a skeleton | ore chest; walls and ceiling have random ore |
| `room_crypt` | 2 skeletons, sometimes a zombie | supply chest |
| `loot_vault` | 2 armed and armoured guards | vault chest, 2 ore barrels |
| `rest_campfire` | none | food barrel |

- **Mobs**: most mobs only turn up some of the time, and none appear in the rooms next to the start room. Each one rolls its equipment from a loot table when the room is built, so some carry a weapon and some don't. A weapon or armour piece has a 30% chance to drop (50% from vault guards) when you kill the mob, and it comes out damaged, so you can repair it in an anvil.
- **Chest loot** is mostly weapon materials: raw ores, ingots, sticks, leather, string, with diamonds and netherite scrap in the vault. All vanilla items, so they work with Truly Modular, Tetra or plain crafting.
- **The mine** uses a room processor list (`worldgen/processor_list/rooms/room_mine.json`) that turns the placeholder purple wool into stone or ore: coal, iron, copper, gold, redstone, lapis, sometimes diamond.

```
datapack/data/
├── endlessgeneration/
│   ├── structures/rooms/*.nbt                 rooms
│   └── worldgen/processor_list/rooms/room_mine.json
└── exampledungeon/loot_tables/
    ├── chests/     start, supplies, ores, armory, vault, rest
    └── equipment/  melee, miner, ranged, axe, guard   (what mobs hold)
```

### `template/forcedtemplateworld.zip`: the base

A void world with a small base at 0 100 0: crafting tables, Truly Modular workbench, anvil, smithing table, grindstone, furnace, blast furnace, a bed and a chest with a stone sword, bread and torches. A sign explains `/endlessgeneration start` and `/give-up`.

- The example datapack is already inside it (`datapacks/eg_example_dungeon`).
- Survival, Normal difficulty, cheats on. Phantoms are off (`doInsomnia false`).
- Put it in the instance's `config` folder. Forced Template World then copies it for every new world.

The Truly Modular workbench is a block from that mod. Without Truly Modular installed it's just missing from the base.

## Changing it

- **Loot and equipment**: edit the JSON files. `/reload` picks up loot table changes.
- **Rooms**: `tools/make_rooms.py` writes all the room files. Edit it and run `python3 tools/make_rooms.py` (no extra Python packages needed). Or load a room in game with a structure block, change it and save it again; see the Endless Generation README.
- **Mob settings** live in each mob's data: `ForgeData:{endlessgeneration:{chance, min_depth, equipment, drop_chance}}`. See "Mobs" in the Endless Generation README.

After changing the datapack, copy it into the world's `datapacks` folder (and into the template zip). Processor list changes need the world to be reopened.
