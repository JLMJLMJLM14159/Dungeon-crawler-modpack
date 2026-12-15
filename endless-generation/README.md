# Endless Generation

A Forge 1.20.1 mod. Step on a start pad (or type `/start-dungeon`) and you're teleported into a separate dungeon dimension. The dungeon builds itself room by room as you explore. It's split into **floors**: find and kill each floor's boss to go down to the next, harder floor. Floors keep going until you die or give up.

## Playing

| Command | What it does |
|---|---|
| `/start-dungeon` | Starts a run. You spawn in a start room. Needs cheats (op), because players are meant to use a start pad (below). |
| `/give-up` | Ends your run and sends you to your bed (or charged respawn anchor), or to world spawn if you don't have one. Set `returnToStartPoint = true` in the server config to go back to where you started the run instead. |

### Start pad

Let players without cheats start a run by standing on a block. Put a command block somewhere near
spawn (under the floor is fine), set it to **Repeat** and **Always Active**, and give it:

```
execute as @a at @s if block ~ ~-1 ~ minecraft:crying_obsidian run start-dungeon
```

Swap `minecraft:crying_obsidian` for the block you want as the pad. Don't put the pad where
`/give-up` sends players (their bed, or world spawn), or they'd be sent straight back in.
In a party the start pad works like the dungeon's pads (below): everyone at once, or half or more of the party for
30 seconds. Offline members count towards the party's size. Members on the death screen count too, and are
respawned and brought along when the run starts; someone who died standing on the pad still counts as on it.
On a dedicated server, set `enable-command-block=true` in `server.properties`.

- **A run ends** when you die, use `/give-up`, or leave the dungeon dimension (e.g. by `/tp` or a portal). Your next run starts fresh. (In a party it's per player: see Parties.)
- **Leaving the game doesn't end a run**, and neither does a crash. The rooms are kept and you carry on where you were next time you join.
- **You keep your items and XP** when you die in the dungeon. Set `keepInventoryOnDeath = false` in the server config to turn this off.
- **Beds and respawn anchors** don't work in the dungeon. They show "You can't rest here." and don't explode.
- **Each player gets their own run** (or each party, see below) in their own area of the dimension, so runs never overlap.
- **Old runs are cleared**, not deleted. When a run ends, its rooms are turned back into air a few rooms per tick (`clearRoomsPerTick` in the config). The next run reuses the same space. The dimension folder is never wiped.

### Floors

- Each floor is a **finite** area around its start room. The **boss room** is at one edge of it, in a random direction.
  That direction goes `floorSize` rooms out (6 on floor 1, then `floorSizePerFloor` = 2 more each floor, up to
  `floorSizeMax` = 30). The other three directions only go **half as far**, so if you head the wrong way you hit
  the edge quickly.
- The boss room's way in is **walled up for good** as soon as it's built (`lockBossRoom`, on by default). In the room in
  front of it there's a 2×2 **pad** of gilded blackstone (`bossPadBlock`). Standing on it takes you (and your whole
  party) into the boss room, and the boss (`bossMobs`, a **wither** for now) appears in the middle of it. There's no
  way back: the only way out is down.
- **Pads** (the boss room's pad and the way down) work straight away when everyone still playing stands on them. With
  half or more of the party on one they count down 30 seconds (`padWaitSeconds`) and then work for everyone; the
  action bar shows how many are on it and the time left. Dead members watching aren't counted, so on your own a
  pad works at once. Members who are offline **are** counted, so nobody gets left behind by accident; if someone
  isn't coming back, the leader can `/party kick` them.
- Someone who logs back in after the boss room has opened is put straight into the boss room.
- The boss room comes with a small **exit room** (an `exit` room), built at the same time behind another of its
  doorways (across from where you come in if there's space). That doorway stays walled up, and during the fight the
  way you came in is walled up too. When every boss is dead, only the exit room's doorway opens. A 2×2 of **crying
  obsidian** (`exitBlock`) is in the middle of the exit room: stand on it to go down to the next floor. With no `exit`
  rooms, or no space for one, the crying obsidian appears in the middle of the boss room instead, and anyone standing
  there when it appears has to step off and back on.
- **Better loot deeper down**: in a run, players get +1 **Luck** per floor after the first (`lootLuckPerFloor`).
  Loot tables whose entries have a `quality` give the better entries more often (the example dungeon's tables do).
  It's removed when you leave the dungeon.
- **Every floor is harder**: dungeon mobs get +25% health (`mobHealthPerFloor`) and +15% attack damage
  (`mobDamagePerFloor`) for each floor after the first.
- **Bosses** scale on their own: 35% of their normal health on floor 1, +20% a floor after that
  (`bossHealthFloor1`, `bossHealthPerFloor`), and half their normal damage on floor 1, +15% a floor
  (`bossDamageFloor1`, `bossDamagePerFloor`). A floor 1 wither has about 105 health instead of 300.
- Depth (shown in messages and on the map) counts from the current floor's start room.
- **Dying ends the run.** The next run starts again on floor 1, or on the world's checkpoint floor (see Waystone).
- **Refills**: entering the dungeon, going down a floor and going home refill your health, hunger and (with Mana Bar)
  mana. Turn this off with `refillBetweenFloors = false`.

### Party size (1.22.0+)

Mobs and bosses are scaled for how many players are in the run, on top of the floor scaling. One player gets an
easier dungeon than before: health and damage ×0.75 (`soloHealth`, `soloDamage`). Each extra player adds +0.35 to health
and +0.10 to damage (`healthPerExtraPlayer`, `damagePerExtraPlayer`): 2 players 1.10 / 0.85, 3 players 1.45 / 0.95,
4 players 1.80 / 1.05. Mobs that only turn up some of the time turn up more often: +25% of their chance per extra player
(`mobChancePerExtraPlayer`), never above certain. Every member counts, downed or dead ones too. Each mob is scaled when
it's made, so a player joining or leaving only changes mobs from then on. Arrows and other things a mob causes are
scaled too. Minecraft caps health at 1024: a mob meant to have more (a big party's boss on a deep floor) takes
less damage from each hit instead, so it's as tough as it should be. Mobs made by other mobs or by spawner blocks
(vexes, slimes splitting, the nether room's blazes) aren't scaled. A run flagged `Run.countAsOnePlayer` counts as one
player; it's for the coming competitive mode and has to be set before the run's first rooms are built.

### Waystone (checkpoints)

A **Waystone** is crafted from a nether star (each floor's wither drops one) in the middle, 4 diamond blocks on the
sides and 4 crying obsidian in the corners. Right-click it in the dungeon on a floor deeper than the checkpoint: it's
used up, and from then on **every run in the world** (anyone's, solo or party) starts on that floor, at that floor's
difficulty. There is one checkpoint for the whole world, and everyone online is told when it moves. It does nothing
(and isn't used up) on floor 1, outside a run, or on a floor no deeper than the checkpoint. (Before 1.20.0 each player
had their own; an older world keeps the deepest of them.)
- **Where floors are built:** each player has two areas of the dungeon dimension, 16,384 blocks apart. Floors take
  turns between them. When you go down, the next floor is built fresh in the other area and the floor you left is
  wiped back to air in the background, so the dimension never fills up with old floors. (The dimension can't be
  deleted and remade while the server is running; wiping the old floor's blocks does the same job.) Anything you
  leave on the ground on a floor is gone once you go down.
- **Mob info**: every dungeon mob carries its floor in its Forge data (`endlessgeneration_floor`, plus
  `endlessgeneration_boss` for bosses), for add-ons to read. **Endless Generation Mob Info** shows it above the mob
  with TES.
- **Spawner mobs**: any mob that comes out of a mob spawner (and every challenge-wave mob, whose reward is the chest) gets `endlessgeneration_spawner: 1b` in its Forge data
  (dungeon or not). Loot tables can leave them out of bonus drops with an inverted `entity_properties` condition on
  `{ForgeData:{endlessgeneration_spawner:1b}}`.
- **Blocks are protected**: explosions and mobs (like the wither) can't break blocks in the dungeon. Turn this off
  with `protectRooms = false`.

### Parties (co-op)

Play a run together, on a server or a world opened to LAN (the modpack includes **e4mc**, which gives a LAN world a
public address your friends can join from anywhere). Nobody needs cheats for these:

| Command | What it does |
|---|---|
| `/party invite <player>` | Invites a player (they get a clickable **[Accept]**). Makes you the leader of a new party if you aren't in one. Only the leader can invite. |
| `/party accept` | Joins the party you were invited to. |
| `/party leave` | Leaves the party (and its run, if you're in it with others). If the leader leaves, the next member becomes leader. |
| `/party list` (or `/party`) | Shows the members: leader, online or not, on which floor, dead and watching. |
| `/party kick <player>` | Leader only. Takes them out of the party and its run (online or not). |
| `/party disband` | Leader only. Ends the party. A run that's going on carries on. |

- **The party starts the run together** from the start pad (everyone on it, or half or more for 30 seconds), and it
  **brings in every member** who is online and not in a run of their own. The run starts on the world's
  checkpoint floor.
- **The party shares one dungeon**: the same rooms, the same boss and the same way down. The boss room's pad and
  the way down take the whole party at once (see Pads above).
- **No friendly fire**: party members can't hurt each other, with hits, arrows and other projectiles, or magic (such
  as Mana Charms' rings). Players who aren't in your party can still be hurt as normal. Set `partyFriendlyFire = true`
  in the server config to allow it.
- **Downed, not dead**: a hit that would kill you while a teammate is still up leaves you **downed** instead. You
  crawl, can't attack or use anything, mobs ignore you and nothing hurts you (except the void and `/kill`). A
  teammate **right-clicks you** to revive you with 3 hearts. After 30 seconds (`downedSeconds`; 0 turns it off) you
  bleed out and die. If everyone still up goes down, they all die. Going down a floor gets you up again. Leaving the
  game while down counts as bleeding out. Solo, or as the last one up, you die as normal. `reviveHealth` sets the
  health you come back with.
- **When you die** and someone in the party is still playing, you **watch** through a teammate's eyes until they beat
  the boss: you can't fly around on your own, and **sneak** switches to the next teammate still playing. When they go down, you come back on the new floor (with what you were carrying, unless an inventory add-on
  takes some of it away), in your old game mode and refilled.
- **The run ends** when everyone in it is dead, has used `/give-up` or has left. `/give-up` only takes *you* out.
- **A Waystone** sets the checkpoint for the whole world, party or not.
- Leaving the game mid-run is fine: when you come back you rejoin the party on the floor it's on now.

### For add-on makers

Endless Generation posts `com.endlessgeneration.api.DungeonRunEvent`s on the Forge event bus (server side):
`Entered` (a run started for this player), `FloorCleared` (they reached a new floor after its boss died; for dead
party members, when they come back), `Died` (died in a run) and `Left` (out of the run alive, with a reason:
`GAVE_UP`, `KICKED`, `LEFT_PARTY`, `LEFT_DUNGEON`, `RUN_OVER`).

Before a run starts it posts `DungeonRunEvent.Starting` (cancellable; `getPlayers()` is everyone coming, the player
starting it first). Call `refuse(message)` to stop the run: nothing is built, nobody moves, and that player sees the message. Dungeon
Skills uses this to keep players out until they've picked a class.

`com.endlessgeneration.api.DungeonParties` says who a player shares their run with: `runMateIds(player)` (everyone in
the run, the player included, online or not; the player alone without a party; empty outside a run) and
`runMates(player)` (the online ones).

### Map

The map is a separate add-on, **Endless Generation Map**. Install it next to this mod to get a chunk-by-chunk map (M) and a minimap of your run. This mod still remembers which rooms you've been in, so the add-on can be added in the middle of a run.

The config file is `serverconfig/endlessgeneration-server.toml`, inside the world folder.

## How the dungeon is built

- The dungeon sits on a grid of **cells**. Each cell is one chunk, 16×16 blocks.
- Every room fills a whole number of cells: 1×1, 2×1, 2×2 and so on.
- Each room has **doorways** on its edges. When you walk into a room, every doorway of that room gets a room built behind it, and so does every doorway one room further on. You never see the edge.
- If a doorway leads to a cell that already has a room, it connects when that room has a doorway facing back. Otherwise it's bricked up. Doorways with nothing that fits are also bricked up.

### Room types

The type is the first part of the file name, before the first `_`. For example, `corridor_corner.nbt` is a `corridor`.

| Type | When it appears |
|---|---|
| `start` | Only as the first room of a run. Needs at least one. |
| `corridor` | Common (weight 50). |
| `room` | Common (weight 30). |
| `loot` | From 3 rooms deep (weight 8). |
| `rest` | Once 12 rooms have been built since the last rest room (weight 40). |
| `boss` | Once per floor, at the floor's edge in the boss direction. It may stick out past the edge. The mod includes `boss_arena` (32×32, 8 tall). If there are no boss rooms, an ordinary `room` is used instead. |
| `exit` | Never picked on its own. Built with the boss room, behind one of its other doorways, which stays walled up until the boss is dead. Give it one doorway. The example dungeon includes `exit_portal` (16×16). |

**Challenge rooms** are rooms whose name starts with `room_challenge` (picked like other rooms) or `loot_challenge`
(as rare as loot rooms). Save one
`challengeStartBlock` (a polished blackstone pressure plate by default) and one `challengeRewardMarker` (a lodestone)
in the room. Stepping on the plate starts the waves: `challengeWaves` mobs (3, then 4, then 5), picked from
`challengeMobs` (`"mob@first floor"`, so wither skeletons only from floor 3), scaled like other dungeon mobs. Kill each
wave to get the next. Beat them all and the lodestone becomes a chest facing the plate, with loot table
`challengeLootTable` (`exampledungeon:chests/challenge`). The chest is a `challengeChestBlock`: by default Deep Pockets' safe chest (green, loot inside is Safe, each player gets their own copy), or a plain chest without Deep Pockets (with Lootr, everyone still gets their own copy). If nobody in the run
is within `challengeLeaveDistance` (24) blocks of the plate, the challenge is abandoned (the mobs stay) and can be
started again. Each room can only be won once.

A room with only one doorway is a dead end. Dead ends are only picked while the floor still has at least 2 other unexplored doorways, so it can never close itself off. Doorways that lead past the floor's edge are bricked up, except where the boss room goes. If a floor ever runs out of doorways before the boss room is built, the boss room goes behind the last one.

Give a boss room a second doorway (opposite the first is best) for the exit room. Boss rooms with space behind a second doorway for an exit room are picked over ones without. A boss room has no mobs saved in it normally: the boss from `bossMobs` is spawned when the party comes in through the pad. Mobs you do save in a boss room count as bosses too and have to die before the way down opens. Make boss rooms tall enough for the boss, but not much taller: a wither is 3.5 blocks tall and flies up to the ceiling, so with more than about 6 blocks of air inside it's out of sword reach. The built-in arena has 6, and two doorways; the mod also includes a plain `exit_portal` room (no chest).

### Rooms for deeper floors

Put `f` and a floor number in a room's file name, after the type, to keep it off the floors above that one: `room_f3_forge.nbt` is only picked on floor 3 and deeper, `loot_f4_obsidian.nbt` on floor 4 and deeper. Rooms without one can be picked on every floor, so deeper floors get the old rooms plus the new ones. Works for every type except `start`, which is always the first room.

Put `to` and a floor number in the name to stop a room appearing after that floor (Endless Generation 1.21.0+; older versions ignore it): `room_to8_crypt.nbt` turns up on floors 1 to 8 only, `room_f3_to9_cells.nbt` on floors 3 to 9.

## Making your own rooms

Rooms are ordinary structure files (`.nbt`) saved with a **structure block**. Put them in

```
data/<any namespace>/structures/rooms/<type>_<name>.nbt
```

either inside the mod jar or in a **datapack**. Datapack rooms are added to the mod's rooms, and the mod picks them up the next time a run starts.

### Rules for a room

1. **Size**: the width (X) and length (Z) must be multiples of 16: 16, 32, 48 and so on. The height can be anything. The built-in rooms are 7 tall: floor at the bottom, ceiling at the top.
2. **Walls**: build a solid wall around the edge so rooms don't see into each other.
3. **Doorways**: put a doorway in the **middle 4 blocks** of a 16-block wall, block 6 to 9 counted from 0. Make it **4 tall**, starting just above the floor. Every room uses the same spot, so any doorway lines up with any other.
4. **Mark every doorway with a jigsaw block** in the **floor**, right under the doorway, in the outer edge row (the same row as the wall). Use one per doorway, under any of blocks 6 to 9; 7 or 8 is tidiest. Doorways connect by which cell and side they're on, so the exact block doesn't matter, but it must be under the gap or unused doorways won't get bricked up.

   ```
   wall blocks:  0 1 2 3 4 5 | 6 7 8 9 | 10 11 12 13 14 15
                 W W W W W W | . . . . | W  W  W  W  W  W
                                 ^ jigsaw in the floor under the gap
   ```
   On walls longer than 16, each 16-block section can have its own doorway at blocks 6 to 9 of that section (on a 32-block wall: 6–9 and 22–25).
   - Set its **orientation** so the front (the arrow) points **out** of the room, with "up" as up. With a command: `/setblock X Y Z jigsaw[orientation=north_up]` (or `south_up`, `east_up`, `west_up`).
   - Set **Turns into** to the floor block you want there, e.g. `minecraft:stone_bricks`. The jigsaw is swapped for it when the room is built.
   - The other jigsaw fields (name, target, pool) aren't used.
5. **Bricked-up doorways**: you don't need to do anything. Unused doorways are filled with the wall block next to them.
6. **Loot**: use chests with a loot table. See [Loot chests](#loot-chests) below.

### Loot chests

1. **Place an empty chest** where you want it, facing the way you want.
2. **Give it a loot table.** Look at the chest and run (press F3 to see the block's X Y Z):
   ```
   /data merge block X Y Z {LootTable:"minecraft:chests/simple_dungeon"}
   ```
   Or place it with the table in one go: `/setblock X Y Z chest[facing=south]{LootTable:"mypack:chests/dungeon"}`.
   Or get chests that already have it, to place by hand: `/give @s chest{BlockEntityTag:{LootTable:"mypack:chests/dungeon"}} 64`.
3. **Don't open it** before saving the room. Opening it fills it with loot and removes the loot table, so the room would always have those exact items.
4. **Save the room** with the structure block as usual. The loot table is saved with it, and the loot is rolled fresh every time the room is built.

Barrels, trapped chests and shulker boxes work the same way.

**Your own loot table** goes in `data/mypack/loot_tables/chests/dungeon.json` (the folder is `loot_tables`, plural, in 1.20.1):

```json
{
  "type": "minecraft:chest",
  "pools": [{
    "rolls": { "min": 2, "max": 5 },
    "entries": [
      { "type": "minecraft:item", "name": "minecraft:bread", "weight": 10,
        "functions": [{ "function": "minecraft:set_count", "count": { "min": 1, "max": 3 } }] },
      { "type": "minecraft:item", "name": "minecraft:iron_ingot", "weight": 5 },
      { "type": "minecraft:item", "name": "minecraft:diamond", "weight": 1 }
    ]
  }]
}
```

**Chests that are only sometimes there:** use a [weighted rule](#random-block-swaps) on the chest. The loot table is kept when the chest stays a chest:

```json
{ "input": "minecraft:chest", "outputs": { "minecraft:chest": 1, "minecraft:air": 2 } }
```

That's a 1 in 3 chance of a chest. Put it in the room's own list, not the shared one, unless you want it for every chest.

**Lootr:** nothing to set up. With [Lootr](https://modrinth.com/mod/lootr) installed, every chest, barrel or shulker box that has a loot table becomes a Lootr container when its room is built, so each player gets their own loot. This was tested with Lootr 0.7.35 for Forge 1.20.1. It won't happen if a modpack adds `endlessgeneration:dungeon` to Lootr's dimension blacklist, or the loot table to Lootr's loot table blacklist.

### Mobs

Mobs saved in a room (turn on **Include entities** in the structure block before saving) are placed every time the room is built. Give them `PersistenceRequired:1b` so they don't despawn while you're in another room. They're removed with the rest of the run when it ends.

A room mob can also carry settings, which Endless Generation reads when the room is built:

```
/summon zombie ~ ~ ~ {PersistenceRequired:1b,ForgeData:{endlessgeneration:{chance:0.6f,min_depth:2,equipment:"mypack:equipment/weapons",drop_chance:0.3f}}}
```

| Setting | Default | What it does |
|---|---|---|
| `chance` | 1 | How likely the mob is to be there at all. `0.6f` = 60%. |
| `min_depth` | 0 | The mob is only there when the room is at least this many rooms from the start. `2` keeps mobs out of the rooms next to the start room. |
| `equipment` | none | A loot table rolled when the room is built. Armour goes on the matching slot, anything else in the main hand, then the off hand. |
| `drop_chance` | 0.25 | How likely each piece of that equipment is to drop when a player kills the mob. As in vanilla, a dropped item comes out damaged. |

Without `equipment`, most mobs spawn empty-handed (skeletons too, so give them a bow). An equipment table is an ordinary loot table; add an `empty` entry to make some mobs unarmed:

```json
{
  "type": "minecraft:chest",
  "pools": [{
    "rolls": 1,
    "entries": [
      { "type": "minecraft:empty", "weight": 30 },
      { "type": "minecraft:item", "name": "minecraft:stone_sword", "weight": 15 },
      { "type": "minecraft:item", "name": "minecraft:iron_axe", "weight": 8 }
    ]
  }]
}
```

### Random block swaps

Rooms can change blocks at random as they're placed, e.g. "some stone bricks become mossy". This uses **processor lists**, data files in

```
data/<namespace>/worldgen/processor_list/...json
```

Two lists are applied to each room, in this order:

1. **The room's own list**, if there is one, with the same name as the room: room `mypack:rooms/room_library` uses `data/mypack/worldgen/processor_list/rooms/room_library.json`.
2. **The shared list** for every room: `data/endlessgeneration/worldgen/processor_list/rooms.json`. The mod ships one that makes about 20% of stone bricks mossy or cracked and 15% of deepslate bricks cracked. Put a file with the same path in a datapack to replace it.

Because the room's own list runs first, it can turn placeholder blocks into ordinary ones and the shared list then still roughens them up.

**Weighted lists** (`endlessgeneration:weighted_replace`): each matching block becomes a random pick, weighted by the numbers.

```json
{
  "processors": [{
    "processor_type": "endlessgeneration:weighted_replace",
    "rules": [
      { "input": "minecraft:purple_wool",
        "outputs": { "minecraft:stone_bricks": 60, "minecraft:mossy_stone_bricks": 30, "minecraft:cracked_stone_bricks": 10 } },
      { "input": "#minecraft:logs",
        "outputs": { "minecraft:spruce_log": 3, "minecraft:stripped_spruce_log": 1 } },
      { "input": "minecraft:red_wool",
        "outputs": { "minecraft:air": 1, "minecraft:cobweb": 1, "minecraft:chest[facing=north]": 1 },
        "copy_properties": false }
    ]
  }]
}
```

- **`input`**: a block id, or a block tag starting with `#`. The first rule that matches a block is used.
- **`outputs`**: block ids (optionally with a state, like `minecraft:oak_stairs[half=top]`) and their weights. Weights don't need to add up to 100.
- **`copy_properties`** (default `true`): copies the input's properties (facing, axis, waterlogged...) onto the output where the output has them, so stairs stay facing the same way. Turn it off to use exactly the state you wrote.
- Block entity data (like a chest's loot table) is kept if the new block can hold it.

**Blocks that need support** (redstone dust, torches, ladders, carpets...) are removed if a swap leaves them with nothing to stand on, e.g. dust whose floor was swapped to air. They vanish without dropping anything.

**Placeholder blocks** give you per-spot control: build with a block you'd never use for real (purple wool, red wool...) wherever you want a random choice, and give each placeholder its own rule. You can see every random spot while building.

**Vanilla rules** also work in the same files, e.g. vanilla's `minecraft:rule` processor with `minecraft:random_block_match`, the same thing villages and trail ruins use. Any vanilla processor works.

**Note:** processor lists are loaded when the world starts, so after editing one, leave and rejoin the world (`/reload` isn't enough). Room `.nbt` files in a datapack only need `/reload`.

### Quick structure block guide

1. Get a structure block: `/give @s structure_block`. Place it next to your room.
2. Right-click it and set the mode to **Save** (the button at the bottom-left cycles Save / Load / Corner / Data).
3. **Structure Name**: `mypack:rooms/room_library`. The namespace is the part before `:`. The rest must start with `rooms/` followed by the type.
4. **Relative Position**: the offset from the structure block to the room's corner. **Structure Size**: e.g. `16 7 16`. Turn on **Show bounding box** to see the outline.
5. Click **SAVE**. The file is written to `saves/<world>/generated/mypack/structures/rooms/room_library.nbt`.
6. Copy it into your datapack as `data/mypack/structures/rooms/room_library.nbt`. Note the folder is called `structures` (plural) in 1.20.1.
7. To edit it later, set the mode to **Load**, type the same name, click **LOAD** twice (the first click only shows the outline), make your changes, then save again.

Tips:
- Air inside a room is placed as air. Structure void blocks (`/give @s structure_void`) are skipped instead, leaving whatever was already there.
- Use `/start-dungeon` in a test world to try your rooms straight away.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`.
