# Playtest fixes: design

Date: 2026-12-13. Status: draft for approval.

## Why

After about an hour of playing the pack (Forge 1.20.1), the owner found it too punishing and too slow in places.
These were the problems:

- the boss is far too strong for a first floor, and its room is too dark to see it
- an hour of play gave almost no rings or charms
- mining felt like a chore: it took ages, felt compulsory every time, and half of it could be lost
- items behaved unfairly: your own dropped items and thrown weapons came back as Temporary
- Deep Pockets was messy to look through
- some visual bugs

The goal is a pack that feels fair and rewards effort. You shouldn't feel forced into chores, and you shouldn't lose
things you already owned.

**Anti-goals:**
- Making Temporary pointless. Loot you *find* during a run must still be at risk until you go down a floor (or use the
  strongbox, below).
- Anything that stops items stacking. No new NBT on stackable items.

## Mods touched

| Mod | Repo folder | Changes |
|---|---|---|
| Quick Loot | `quick-loot` | 1 |
| Endless Generation (EG) | `endless-generation` | 2, 9 |
| Deep Pockets (DP) | `deep-pockets` | 3, 5, 6a, 8 |
| Sturdy Anvils | `sturdy-anvils` | 10 |
| Example dungeon | `example-dungeon` | 2 (light), 5 (room), 6, 7, 11a, 11b, 12 |
| Dungeon Orbs (new) | `dungeon-orbs` | 11c |
| Locked Blocks (data only, in example dungeon) | `example-dungeon` | 12 (spawner breakable) |

Each change is released as usual: a release note per mod, then CI, the download page and the updater.

## Decisions

### 1. Quick Loot: looted barrels look opened

Lootr barrels don't change to their "opened" look after a shift-click quick loot. Lootr chests redraw every frame, but
barrels only redraw on a block update.

- After a quick loot of a Lootr container, send a block update for that position (`sendBlockUpdated`), so the player's
  game redraws it.
- Confirm the cause in game before fixing it.

### 2. Boss: weaker early, grows by floor, brighter room

- **Health:** the boss's max-health multiplier on floor *f* is `0.35 + 0.20 × (f − 1)`:

  | Floor | 1 | 2 | 3 | 4 | 5 |
  |---|---|---|---|---|---|
  | Multiplier | 0.35 | 0.55 | 0.75 | 0.95 | 1.15 |

  It keeps going up after that. For bosses this **replaces** `mobHealthPerFloor`, which still applies to normal mobs.
- **Which mobs count as the boss:** every mob in a room's `bossMobs`. That means both the ones spawned from config
  `bossMobs` (the wither) and any mobs saved inside the boss room file. *(Builder-check answer, my call.)*
- **Damage:** every hit the boss deals is multiplied by `0.5 + 0.15 × (f − 1)`. That covers its skulls, their
  explosions and its melee: any damage whose source entity or direct entity is the boss, or a projectile it owns.
  For bosses this also **replaces** `mobDamagePerFloor`: no attack-damage attribute modifier goes on a boss. The new
  multiplier is the only damage scaling it gets, so the numbers match the table. *(My call.)*
- **Config:** the numbers are EG config values: `bossHealthFloor1` 0.35, `bossHealthPerFloor` 0.20,
  `bossDamageFloor1` 0.5, `bossDamagePerFloor` 0.15.
- **Testing:** the formulas are pure functions with unit tests.
- **Light:** the boss arena in the example dungeon gets much brighter, so you can easily see the wither anywhere in the
  room. The builder picks the light source. Invisible `minecraft:light` blocks at level 15, or more shroomlights, are
  both fine, but the wither must not be able to break them (`protectRooms` already covers this).

### 3. Safe stays safe, wherever it is (DP)

Today, anything you pick up during a run becomes Temporary, including your own Safe items you dropped or threw.

**New rule:** a Safe item that leaves your inventory as an entity in the world keeps being Safe.

- **Which items:**
  - items you drop (Q, or dragged out of a menu)
  - pickup-able projectiles you launch: tridents, arrows from a bow or crossbow, Truly Modular throwables, and any
    `AbstractArrow` whose pickup is allowed
  - drops from blocks you mine during a run (see 6)

  Held items are always Safe, because Temporary items can't be held, so every projectile a player launches is Safe.
- **How it's marked:** on the **entity** (its persistent data: a "safe" flag and the owner's UUID), never on the item
  stack. So it stacks normally once it's picked up.
- **Picking it up:** a marked entity goes into the picker's **Safe**, whoever the picker is. A teammate picking up your
  dropped sword gets it as Safe.
- **Merging on the ground:** a marked item entity must not merge with an unmarked one, so Safe and Temporary drops don't
  mix. Two marked ones only merge if they have the **same owner**, so getting your items back when you die is never
  ambiguous. *(My call.)*
- **Dying:** when a player dies (in or out of a run), every marked entity they own that's still in a loaded chunk is
  removed, and its item goes into their Safe storage as it was, durability unchanged.
  - Entities in unloaded chunks stay where they are, and are still Safe when picked up later.
- **Known limit:** if a mob picks up a dropped item, the mark is lost. If the mob drops it again, it's Temporary.

### 4. (merged into 3)

### 5. Strongbox: a block in the safe room (DP and example dungeon)

- **The block:** a new DP block, `deeppockets:strongbox`, a small iron-bound chest look (texture made like the other
  DP/Mana Charms textures).
- **Where:** the example dungeon puts one in **every** `rest_campfire` room.
- **Right-click during a run:**
  - Every member of the clicker's party who is in that run gets their whole Temporary moved into Safe. This is the same
    as going down a floor (`Storage.promote`).
  - Online members get it now. Offline members get it when they next log in, if their run is still going (keep a
    pending set in DP's saved data).
  - Without a party, only the clicker.
  - Then the block turns into air. Each member gets a chat line: "The strongbox keeps your finds safe."
- **Right-click outside a run:** nothing happens. Show "Only works during a run" above the hotbar.
- **Party data:** DP gets the members from EG. If EG has no API for party members yet, add a small one to
  `com.endlessgeneration.api`.

### 6. Mining: quick veins that pay out, and a new challenge room (example dungeon, DP, EG)

**6a. Quick ore veins.**
- `room_mine` becomes quick: no more 3-block-thick walls. It has about 8–12 exposed ore blocks on the walls, richer
  than now (fewer coal, more iron, gold, diamond and emerald, plus a little crying obsidian on deeper floors).
- It should take about 20 seconds to clear with a stone/iron pickaxe.
- Ore weights for deeper floors follow the current mine's pattern. The builder picks the exact numbers.
- **Mined drops are Safe:** with DP's marked-entity rule (3), item entities that drop from a block a player breaks
  during a run are marked Safe, owned by that player. In practice Locked Blocks only lets players break the mine's
  stone and ore.

**6b. Challenge room (new: `room_challenge`, from floor 1).**
- **How it works:**
  1. The room has a start plate (a pressure plate or a distinct block on the floor) and a locked reward chest.
  2. Stepping on the plate starts **3 waves**: 3, then 4, then 5 mobs, each spawned once the previous wave is dead.
  3. Mobs come from the floor's normal hostile mix (zombie, skeleton, spider, plus the deeper-floor mobs on deeper
     floors) and get the usual floor scaling (`RoomMobs`).
  4. When the last wave dies, the reward chest opens. Its loot table is `exampledungeon:chests/challenge`: vault-like
     quality with a 40% ring/charm chance. Its loot goes **straight into Safe**, not Temporary.
- **Rules:**
  - The doors don't lock. Walking away (more than about 24 blocks from the plate) cancels the challenge. Leftover mobs
    stay, and the plate can be used again.
  - In a party, anyone can start it.
  - **One clear per room.** Once the last wave dies, the room is done for good: the plate does nothing after that (EG
    remembers it in the room's saved state, like `bossState`). So it can't be farmed. *(My call.)*
  - **The reward chest** is placed (or unlocked) only when the room is cleared. It's a normal loot-table chest, so Lootr
    gives each player their own copy, the same as every other chest in the dungeon. Each party member who comes and
    opens it gets a full Safe reward. *(My call: matches how all dungeon chests already work.)*
- **Where the logic lives:** in **EG**, as a general feature. A room whose name starts with `room_challenge` has a start
  plate and reward chest, configurable like the boss pad. The example dungeon supplies the room. The wave sizes are EG
  config values.
- **Safe reward:** DP must not mark the reward chest's contents as Temporary. Use a loot-table allow-list in DP config
  (`safeLootTables`, default `["exampledungeon:chests/challenge"]`), or have EG flag the chest. Builder's choice.
- **How often:** about as often as `loot_vault`.

### 7. More rings and charms (example dungeon)

- New chances: supply chests (`supplies.json`) about **12%**, library chests about **15%**, armory chests from 16% to
  about **30%**.
- Vault, boss and vindicator stay as they are.
- All 20 rings and charms stay equally likely within each table.
- Update `tools/test_loot.py` and the README odds.

### 8. Deep Pockets is always sorted

Safe and Temporary are each shown sorted, always. There's no button.

- **Group order:**
  1. weapons: swords, axes, Truly Modular weapons, bows, crossbows, tridents
  2. armour and shields
  3. tools: pickaxes, shovels, hoes, shears, fishing rods, flint and steel
  4. ammo: `#minecraft:arrows`, fireworks
  5. food: edible items
  6. potions: potions, splash and lingering potions, tipped arrows excepted
  7. rings and charms: Curios items
  8. materials: ingots, gems, raw ores, nuggets, dusts, string, sticks, leather, other crafting items not placeable as
     blocks
  9. blocks: `BlockItem`
  10. other
- **Within a group:** A–Z by display name. For the same item with durability, the most worn first.
- **Where it's sorted:** the order lives on the **server**, in the stored list, so slot indices in click packets match
  what the client shows. Sort whenever the list changes.
- **Testing:** the comparator is pure Java with unit tests on group order and tie-breaks. The group of an item can be
  decided outside the pure part.

### 9. Uneven lighting in rooms (EG)

Some copies of the same room (e.g. library) are well lit while others are very dark, so light isn't being worked out
the same way every time a room is built.

- Find the cause first, by reproducing it in game. Likely suspects:
  - lighting not being recalculated when rooms are placed into already-loaded chunks
  - the light block being put in a ceiling spot where it's covered
- Then fix it in EG (relight the room's area after placing it) or in the room files, whichever the cause calls for.

### 10. Everlasting Seal: makes gear unbreakable (Sturdy Anvils)

- **The item:** `sturdyanvils:everlasting_seal`. Recipe: 1 nether star + 1 gold ingot, shapeless, makes 1.
- **Anvil:** gear with durability in the left slot, seal in the right.
  - Output: the same item with `Unbreakable: 1b` and durability set to full.
  - Cost: 1 level. Uses up the seal.
  - Refused for items without durability and for items that are already unbreakable.
- **Tooltip:** vanilla already shows "Unbreakable".
- **Truly Modular:** must check that its items honour `Unbreakable`. If they don't, the seal must make them never lose
  durability some other way (e.g. cancel their damage). Test with a Truly Modular sword and a bow.

### 11. Mob drops: no junk, bonus loot, orbs

**Why:** mobs were just "blockers to loot" that didn't help you.

**11a. Junk filtered** (example dungeon, loot-table overrides under `kubejs/data/minecraft/loot_tables/entities/`):
- Removed:
  - rotten flesh: zombie, husk, drowned, zombie villager
  - carrot and potato: zombie rare drops
  - spider eye: spider, cave spider
  - wither skeleton skull: wither skeleton
- Everything else stays, because it's a Truly Modular material or useful: bone, string, gunpowder, blaze rod, emerald,
  copper, arrows, coal, iron ingot, totem.
- Equipment drops are unchanged.
- The overrides apply world-wide, which is fine: the base has no mobs.

**11b. Bonus loot** (example dungeon): every dungeon mob table gets an extra pool, only when killed by a player.
- About 10% total chance per kill:
  - iron ingot, gold ingot, emerald, diamond (diamond gets more common with luck, the same `quality` approach as chests)
  - enchanted book about 2%, ring or charm about 1.5% (all 20 equally likely), crying obsidian about 1%
- Goes to Temporary like other loot.
- Spawner mobs (12) get **no** bonus loot. Use a condition that checks the mob wasn't spawned by a spawner, e.g. a
  `ForgeData` flag set by EG/Orbs on spawner spawns. Builder's choice of mechanism.

**11c. Dungeon Orbs (new small mod, `dungeon-orbs`, Forge 1.20.1)**
- **Drops:** orb entities drop only from mobs killed in the dungeon dimension, by a player or the player's projectile.
- **Movement:** they float towards the nearest player like XP orbs (same attraction feel) and are used up on touch.
  They never enter any inventory.
- **Kinds** (each kill rolls once, at most one orb):

  | Orb | Chance | Effect |
  |---|---|---|
  | Health | 8% | heals 6 health (3 hearts) |
  | Mana | 6% | +40 mana, via Mana Bar's API; only drops if Mana Bar is installed |
  | Buff | 3% | Strength I or Speed I (50/50) for 20 s |

- **Lifetime:** orbs vanish after 30 s.
- **Config:** all chances, amounts and the lifetime are config values.
- **Spawner mobs:** they drop no orbs. Mobs that came from a spawner are recognised with Forge's `MobSpawnEvent` /
  spawn type `SPAWNER` and flagged.
- **Looks:** small glowing orbs, red (health), blue (mana), gold (buff), rendered like XP orbs.
- **Release:** it gets its own repo folder, its own release notes and a download page card, and goes into the updater
  and mrpack lists like the other mods.

### 12. Nether fortress room (example dungeon, Locked Blocks list)

- **The room:** `room_f3_nether`, 2×2 chunks, from **floor 3**, rare (about as rare as `loot_vault`).
- **Look:** a mini nether fortress.
  - nether brick walls and floors
  - a nether-brick bridge with fences over a fenced lava moat (no falling in by accident)
  - netherrack and magma patches, soul sand with soul fire
  - well lit: glowstone and shroomlight in the ceiling, plus the lava
- **Blaze spawner:** a real `minecraft:spawner` set to blazes, with vanilla spawner settings, on a raised platform in
  the middle.
  - Add `minecraft:spawner` to Locked Blocks' `breakable` tag, so players can break it to stop it.
  - Confirm in game that `doMobSpawning false` (base template) doesn't stop spawners.
- **Mobs** (saved in the room, with the usual chance and min_depth data):
  - 2–3 wither skeletons
  - 2 magma cubes
  - sometimes a zombified piglin: plain piglins would turn into zombified ones in this dimension anyway
- **Chest:** one `nether` chest, a new table `exampledungeon:chests/nether`:
  - blaze rods, nether quartz, gold ingots and nuggets, magma blocks
  - rarely netherite scrap
  - a ring or charm about 30% of the time
- **README:** the room goes in the example dungeon's room table.

## Removed during design

These were discussed and dropped:
- thrown weapons losing half their durability when you die (rule 3 makes them come back whole)
- the Owner's Seal for "always Safe" (rule 3 makes it pointless)

## Calls I made (check these)

- Boss scaling replaces both per-floor rules for the boss, and "boss" means everything in `bossMobs`.
- Safe drops from different players don't merge on the ground.
- A challenge room can only be cleared once, and its reward chest is per player (Lootr), like every other chest.
- A strongbox in every campfire room.
- The Everlasting Seal lives in Sturdy Anvils and costs 1 level.
- The sort group order in 8.
- Boss numbers: 35% health on floor 1, +20% per floor; half damage on floor 1, +15% per floor.
- Charm chances: supply 12%, library 15%, armory 30%.
- Orbs as a new mod (Dungeon Orbs). Its chances: 8/6/3%. Its amounts: 3 hearts, 40 mana, 20 s.
- Nether room from floor 3, and spawner mobs give no orbs or bonus loot.

## Left to the builder

- light sources and textures
- exact ore weights
- challenge mob mix per floor
- wording of new chat lines (plain, like the existing ones)
- whether the challenge reward's Safe status comes from a DP allow-list or an EG flag
- how EG exposes party members

## Testing

- **Unit tests:** pure rules (boss multipliers, sort comparator, wave sequencing if it's pure) get unit tests,
  written first.
- **In game, in the test env:**
  - boss health on floors 1 and 2
  - a barrel's look after a quick loot
  - drop and pick up a Safe item in a run
  - throw a trident, die, and check it's in Safe
  - mined ore is Safe
  - strongbox with two players
  - a challenge room through to its reward
  - sorted panel
  - seal on a vanilla sword and a Truly Modular one
  - the dark-library fix
