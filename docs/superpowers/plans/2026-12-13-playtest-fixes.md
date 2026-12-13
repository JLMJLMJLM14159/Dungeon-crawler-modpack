# Playtest Fixes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the pack fair and rewarding. That means:
- a weaker early boss
- Safe items stay Safe
- a strongbox
- quick mining and a challenge room
- more rings and charms
- sorted pockets
- an unbreakable seal
- useful mob drops and orbs
- a nether room
- fixes for barrel looks and dark rooms

**Architecture:**
- Each mod changes in its own standalone repo (`/home/user/<mod>-1.20.1`), then is mirrored into the modpack repo
  (`/home/user/dungeon-crawler-modpack/<folder>`) and released by a release note.
- Pure rules live in plain-Java classes with JUnit tests. Minecraft glue is checked in game in the test env.
- The example dungeon's rooms come from `example-dungeon/tools/make_rooms.py`, and its loot from the KubeJS data files.

**Tech Stack:** Forge 1.20.1 (47.4.29), ModDevGradle legacyforge, Java 17, JUnit 5, Python 3 (make_rooms, test_loot),
KubeJS data, Lootr, Truly Modular (miapi 1.1.49).

**Spec:** `/home/user/dungeon-crawler-modpack/docs/superpowers/specs/2026-12-13-playtest-fixes-design.md`

## Global Constraints

- Forge 1.20.1, Java 17.
- No new NBT on stackable item stacks. "Safe" marks go on **entities**, never on stacks.
- Temporary must stay meaningful: only items you owned already, mined drops and challenge rewards bypass it.
- Commits use `git -c user.name=JLMJLMJLM14159 -c user.email=JLMJLMJLM14159@users.noreply.github.com`. Messages end
  with the two trailer lines `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` and
  `Claude-Session: https://claude.ai/code/session_01XceUm2Pxvx2MLfR6WA7n4K`.
- No model IDs in commits or files.
- New versions:

  | Mod | Version |
  |---|---|
  | Quick Loot | 1.0.4 |
  | Endless Generation | 1.16.0 |
  | Deep Pockets | 1.4.0 |
  | Sturdy Anvils | 1.1.0 |
  | Dungeon Orbs | 1.0.0 (new) |
  | Example dungeon | 1.0.22 |

- Chat and tooltip text: plain, short English, like the existing lang files.
- Test env: `S=/tmp/claude-0/-home-user/98748457-254b-589b-ab61-183df2067551/scratchpad`.
  - Jars are copied over the version paths the test env already uses (see Task 14).
  - Clear `/root/.gradle/caches/8.14.3/transforms/*/transformed/<jar>` after copying a jar.
  - Scripts: `ws-run.sh` (Dev), `coop-run.sh` (Dev + Friend), `cmd.sh` / `cmd2.sh` to type commands.

## Review Focus

1. **A player dies while their Safe drops sit in an unloaded chunk.** The items must stay in the world and still be
   Safe when picked up later, not be duplicated. Test: Task 6, step 7.
2. **Two players' Safe drops land on the same spot.** They must not merge, and each owner gets back only their own on
   death. Test: Task 6 `OwnedDropsTest.differentOwnersNeverMerge`.
3. **Strongbox clicked by a player who's not in a party, or while a party member is offline.** Solo works. The offline
   member gets the promotion on login, but only if their run is still going. Test: Task 7 `PendingPromotionsTest`.
4. **Challenge room: the player leaves mid-wave, then comes back.** The challenge resets to ready; leftover mobs stay.
   It must never pay out twice. Test: Task 4 `ChallengeRulesTest.cancelThenRestart` and `neverTwice`.
5. **Seal on a Truly Modular item.** It must actually stop durability loss, not just show "Unbreakable". Test: Task 9,
   step 6 (in game).

---

### Task 1: Quick Loot: looted Lootr barrels look opened

**Files:**
- Modify: `/home/user/quick-loot-1.20.1/src/main/java/com/quickloot/QuickLoot.java` (in `lootThroughMenu`, after the
  menu is closed)
- Modify: `gradle.properties` (`mod_version=1.0.4`), `README.md` (one line)

- [ ] **Step 1: Reproduce.**
  - Shift-right-click a Lootr barrel in a run, in the test env.
  - Screenshot: Expected, the barrel still shows its unopened look.
  - If it already looks opened, stop and record a ruling ("can't reproduce").
- [ ] **Step 2: Fix.** After a Lootr loot, call `level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS)` for the
  looted position (and its other half for a double chest).
- [ ] **Step 3: Verify in game.** Loot the same kind of barrel. Expected: the opened look shows straight away.
- [ ] **Step 4: Commit** in the quick-loot repo: "1.0.4: looted barrels look opened".

### Task 2: EG boss scaling (weaker early, grows per floor)

**Files:**
- Create: `/home/user/endless-generation-1.20.1/src/main/java/com/endlessgeneration/BossScaling.java`
- Create: `src/test/java/com/endlessgeneration/BossScalingTest.java`
- Modify:
  - `RoomMobs.java`: bosses skip `scale`'s two modifiers
  - `DungeonEvents.java`: boss spawn applies health; new `LivingHurtEvent` handler for boss damage
  - `Config.java`
  - `README.md`

**Interfaces:**
- Produces:
  - `static double BossScaling.health(int floor, double floor1, double perFloor)`
  - `static double BossScaling.damage(int floor, double floor1, double perFloor)`

  Both return a multiplier.
- Config: `bossHealthFloor1` 0.35, `bossHealthPerFloor` 0.20, `bossDamageFloor1` 0.5, `bossDamagePerFloor` 0.15,
  each a `DoubleValue` with range 0–100.

- [ ] **Step 1: Write the failing test.**
  ```java
  @Test void healthStartsLowAndGrows() {
      assertEquals(0.35, BossScaling.health(1, 0.35, 0.20), 1e-9);
      assertEquals(0.55, BossScaling.health(2, 0.35, 0.20), 1e-9);
      assertEquals(1.15, BossScaling.health(5, 0.35, 0.20), 1e-9);
  }
  @Test void damageStartsAtHalf() {
      assertEquals(0.5, BossScaling.damage(1, 0.5, 0.15), 1e-9);
      assertEquals(1.1, BossScaling.damage(5, 0.5, 0.15), 1e-9);
  }
  @Test void floorBelowOneCountsAsOne() { assertEquals(0.35, BossScaling.health(0, 0.35, 0.20), 1e-9); }
  ```
- [ ] **Step 2: Run** `./gradlew test --tests '*BossScalingTest'`. Expected: compile failure (no class).
- [ ] **Step 3: Implement** `BossScaling`: `floor1 + perFloor * (max(floor,1) - 1)`.
- [ ] **Step 4: Run** `./gradlew test`. Expected: all pass.
- [ ] **Step 5: Wire it in.**
  - **Health:** every mob in `room.bossMobs` gets its MAX_HEALTH multiplied by `health(floor)`, then is set to full
    health. Use a MULTIPLY_TOTAL modifier with value `health - 1`, under its own UUID. The bosses get **no**
    `mobHealthPerFloor` / `mobDamagePerFloor` modifiers. That covers the mobs spawned from config `bossMobs` and the
    ones saved in the boss room (`Planner.placeBoss`).
  - **Damage:** a `LivingHurtEvent` handler multiplies the amount by `damage(floor)` when the source entity, or the
    direct entity's owner, is a boss. The floor comes from the mob's `MOB_FLOOR` persistent data.
  - Mark bosses with a persistent-data boolean `endlessgeneration_boss`, so the hurt handler can tell. The API comment
    already mentions "whether it is that floor's boss".
- [ ] **Step 6: Verify in game.**
  - Floor 1 wither: `/data get entity @e[type=wither,limit=1] Attributes`. Expected: max health ≈105.
  - Wither skull damage on the player is about half of a vanilla wither's.
- [ ] **Step 7: Commit** "Boss is weaker early and grows per floor (bossHealth*/bossDamage* config)".

### Task 3: EG uneven room lighting (diagnose, then fix)

**Files:** decided by the diagnosis. Likely `DungeonEvents.java` / the room placement code, or `make_rooms.py`.

- [ ] **Step 1: Reproduce** with superpowers:systematic-debugging.
  - Start runs until two libraries are built.
  - Compare the light at the same spot in each: F3 "Client Light" block value.
  - Expected: one copy is much darker. Record which chunks, and whether the room was built into a chunk that was
    already loaded.
- [ ] **Step 2: Find the root cause.** Is it no relight after placement, or the light block covered or replaced? Write
  the cause in the ledger.
- [ ] **Step 3: Fix the cause.** If it's a relight problem: after a room is placed, relight its bounding box, e.g.
  `level.getChunkSource().getLightEngine().checkBlock(pos)` for each light source in the room, or a chunk relight
  through `ThreadedLevelLightEngine`. A pure part, if any, gets a test.
- [ ] **Step 4: Verify.** In 5 fresh libraries and the boss room, every light block lights its area: the block light
  next to each light is ≥ 13.
- [ ] **Step 5: Commit** "Rooms are lit the same every time (<cause>)".

### Task 4: EG challenge rooms

**Files:**
- Create: `ChallengeRules.java` (pure), `ChallengeRoom.java` (runtime glue),
  `src/test/java/com/endlessgeneration/ChallengeRulesTest.java`
- Modify:
  - the room state saving (`Run.java`): per-room `challengeState`, kept like `bossState`
  - `DungeonEvents.java`: tick
  - `Config.java`
  - `README.md`
  - lang: chat lines

**Interfaces:**
- Rooms whose template name starts with `room_challenge` are challenge rooms.
- **Start block:** the room file holds one block from config `challengeStartBlock` (default
  `minecraft:polished_blackstone_pressure_plate`). Stepping on it starts the challenge.
- **Reward marker:** the room file holds one `challengeRewardMarker` block (default `minecraft:lodestone`). On clear it
  becomes a chest facing the start block, with loot table `challengeLootTable` (default
  `exampledungeon:chests/challenge`).
- Other config: `challengeWaves` = `[3, 4, 5]`, `challengeLeaveDistance` = 24.
- **Mob mix:** `challengeMobs`, a list of `"entity_id@minFloor"`. Default:
  `["minecraft:zombie@1","minecraft:skeleton@1","minecraft:spider@1","minecraft:husk@2","minecraft:stray@2","minecraft:wither_skeleton@3","minecraft:vindicator@3"]`.
  Spawned mobs go through `RoomMobs.tag` + `RoomMobs.scale`.
- **Pure rules:** `ChallengeRules.State { READY, WAVE(n), DONE }`, and
  `static State next(State s, boolean started, int alive, boolean playerNear, int waveCount)`. It returns:
  - READY → WAVE(0) when `started`
  - WAVE(n) → WAVE(n+1) when `alive == 0` and `n+1 < waveCount`
  - WAVE(last) → DONE when `alive == 0`
  - any WAVE → READY when `!playerNear`
  - DONE stays DONE
- Produces: `ChallengeRoom.REWARD_TABLES`, the loot-table id(s) used for reward chests. Deep Pockets reads its own
  config instead (Task 8). Nothing in code crosses mods.

- [ ] **Step 1: Write failing tests.** In `ChallengeRulesTest`:
  - `startsOnPlate`
  - `advancesWhenWaveDead`
  - `doneAfterLastWave`
  - `cancelThenRestart`: WAVE(1) + `!playerNear` → READY, then started → WAVE(0)
  - `neverTwice`: DONE + started → DONE
  - `staysWhileMobsAlive`
- [ ] **Step 2: Run.** Expected: compile failure.
- [ ] **Step 3: Implement** `ChallengeRules`.
- [ ] **Step 4: Run** `./gradlew test`. Expected: all pass.
- [ ] **Step 5: Runtime.**
  - When a challenge room is built, record the start and marker positions in the room's saved data.
  - **Each second:** read the state, count living wave mobs (by UUID list), check whether any run player is within
    `challengeLeaveDistance` of the start, and apply `next`.
  - **On a new WAVE(n):** spawn `challengeWaves[n]` mobs, picked from the eligible `challengeMobs`, on free floor spots
    of the room.
  - **On DONE:** replace the marker with a chest that has the loot table (Lootr converts it, like other chests), and
    send the chat line "Challenge complete!" to run players within range.
  - **On a cancel:** send "Challenge abandoned." Leftover mobs stay.
- [ ] **Step 6: Verify in game** with Task 12's challenge room: start the challenge, clear 3 waves, the chest appears. Walk away
  mid-wave: abandoned, and it can be restarted. After done, the plate does nothing.
- [ ] **Step 7: Commit** "Challenge rooms: waves, then a reward chest (room_challenge*)".

### Task 5: EG API and spawner flag

**Files:**
- Create: `src/main/java/com/endlessgeneration/api/DungeonParties.java`
- Modify: `DungeonEvents.java` (or a new small handler): mark spawner mobs

**Interfaces (produces):**
- `public static List<ServerPlayer> DungeonParties.runMates(ServerPlayer p)`: the online party members (including `p`)
  in the same run as `p`. Just `[p]` with no party, empty when `p` isn't in a run.
- `public static List<UUID> DungeonParties.runMateIds(ServerPlayer p)`: the same, including offline members whose
  `data.runs` entry shares `p`'s run.
- **Spawner flag:** on `MobSpawnEvent.FinalizeSpawn` with `getSpawnType() == MobSpawnType.SPAWNER`, set
  `mob.getPersistentData().putBoolean("endlessgeneration_spawner", true)`. Loot tables test it with
  `{"condition":"minecraft:inverted","term":{"condition":"minecraft:entity_properties","entity":"this","predicate":{"nbt":"{ForgeData:{endlessgeneration_spawner:1b}}"}}}`.

- [ ] **Step 1:** Implement both. `runMateIds` is built from `PartyBook.partyOf` + `data.runs`, with no new pure logic.
  Add `PartyBookTest`-style coverage only if a pure helper is added.
- [ ] **Step 2: Verify:**
  - `/summon` a blaze through a spawner, then `/data get entity` it. Expected: `ForgeData.endlessgeneration_spawner:1b`.
  - The API is exercised in Task 7.
- [ ] **Step 3: Commit** "API: run mates; mobs from spawners are flagged". Bump `mod_version=1.16.0`, README sections
  for boss scaling, challenge rooms, spawner flag and API. Then write `release-notes/endless-generation-1.16.0.md`
  (Task 14).

### Task 6: DP Safe stays Safe (drops, projectiles, mined drops)

**Files:**
- Create: `/home/user/deep-pockets-1.20.1/src/main/java/com/deeppockets/core/OwnedDrops.java` (pure),
  `src/test/java/com/deeppockets/core/OwnedDropsTest.java`
- Create: `src/main/java/com/deeppockets/SafeEntities.java` (glue)
- Create: `mixin/ItemEntityMixin.java` (merge rule + pickup context), `mixin/AbstractArrowMixin.java` (pickup context)
- Modify:
  - `Storage.pickup`: honour the context
  - `Events.java`: toss, join, break, death
  - `deeppockets.mixins.json`
  - `README.md`

**Interfaces:**
- **Entity persistent data:** `deeppockets_safe_owner` (UUID). Present means "Safe, belongs to this player".
- **Pure (`OwnedDrops`):**
  - `static boolean canMerge(UUID ownerA, UUID ownerB)`: true if both are null, or both are non-null and equal.
  - `static boolean safePickup(UUID owner)`: `owner != null`.
- **Glue (`SafeEntities`):**
  - `static void mark(Entity e, UUID owner)`
  - `static UUID owner(Entity e)`
  - `static final ThreadLocal<Boolean> PICKING_SAFE`
- `Storage.pickup(p, s)` stores into Section.SAFE and unmarks `s` when `PICKING_SAFE.get()` is true. Otherwise it keeps
  today's behaviour.

- [ ] **Step 1: Write failing tests.** In `OwnedDropsTest`:
  - `unmarkedMergeWithUnmarked`: `canMerge(null,null)` is true
  - `markedNeverMergeWithUnmarked`: `canMerge(a,null)` and `canMerge(null,a)` are false
  - `sameOwnerMerges`: `canMerge(a,a)` is true
  - `differentOwnersNeverMerge`: `canMerge(a,b)` is false
- [ ] **Step 2: Run** `./gradlew test`. Expected: compile failure.
- [ ] **Step 3: Implement** `OwnedDrops`. Run: all pass.
- [ ] **Step 4: Mark entities.**
  - **Dropped items:** `ItemTossEvent`, if the stack isn't `Marks.isMarked`, mark the entity with the player.
  - **Projectiles:** `EntityJoinLevelEvent` for an `AbstractArrow` whose owner is a `ServerPlayer` and
    `pickup == ALLOWED`. For Truly Modular throwables: any `Projectile` subclass that has a pickup item. Check which
    class miapi uses in game and record it as a ruling.
  - **Mined drops:** `BlockEvent.BreakEvent` by a player in a run records `(level, pos, player, gameTime)`. An
    `ItemEntity` joining within 1 block of that pos in the same tick is marked with that player.
- [ ] **Step 5: Pickup context.**
  - `ItemEntityMixin` wraps `playerTouch`, and `AbstractArrowMixin` wraps `tryPickup`. When the entity has an owner,
    set `PICKING_SAFE` to true and reset it in `finally`.
  - `ItemEntityMixin` also injects into `isMergable` / `tryToMerge` (whichever 1.20.1 uses), so merging needs
    `OwnedDrops.canMerge`.
- [ ] **Step 6: Death return.**
  - On `LivingDeathEvent` of a `ServerPlayer`, find every loaded entity whose `deeppockets_safe_owner` is that player.
    Look through all server levels, using an owner index kept up to date on join and remove, rather than scanning
    every entity.
  - Discard each one and add its item stack to that player's Safe as it is (`Storage.store(p, stack, SAFE)`).
  - Do this before EG's death handling, at `EventPriority.HIGH`.
- [ ] **Step 7: Verify in game:**
  - Drop a Safe sword in a run and pick it up. Expected: Safe.
  - A friend picks it up. Expected: in the friend's Safe.
  - Throw a trident, die before collecting it. Expected: the trident is in Safe, durability unchanged.
  - Mine an ore in the mine room. Expected: the drop goes to Safe.
  - Dropped Safe sword and a Temporary loot item at the same spot don't merge.
  - Drop an item, `/forceload remove` that chunk (or tp 300 blocks away), die, come back, pick it up. Expected: one
    copy, Safe.
- [ ] **Step 8: Commit** "Safe items stay Safe in the world: drops, throws and mined drops; returned on death".

### Task 7: DP strongbox

**Files:**
- Create:
  - `Strongbox.java`: the block, plus a `use()` handler
  - `core/PendingPromotions.java`: pure, holds a set of UUIDs
  - `src/test/java/com/deeppockets/core/PendingPromotionsTest.java`
  - assets: blockstate, block and item model, a texture `textures/block/strongbox.png` (16×16, iron-bound dark-wood
    chest look, made with a script like `scratchpad/recolour.py`), lang, loot table (drops nothing)
- Modify:
  - `DeepPockets.java`: register the block and block item
  - `PocketsData.java`: save the pending set
  - `Events.onLogin`: apply the pending promotion
  - `build.gradle`: compile-only dependency on the EG API, which is already used via `EgBridge`

**Interfaces:**
- Consumes: `DungeonParties.runMates` / `runMateIds` (Task 5).
- Produces: block id `deeppockets:strongbox` (Task 12 places it).
- **Pure:**
  - `PendingPromotions.add(UUID)`
  - `boolean take(UUID)`: true once, then false
  - `save` / `load` as a string list
- **Use:**
  - In a run: `Storage.promote` for each online run mate. Offline ids go to pending.
  - Set the block to air.
  - Each online mate gets the chat line `deeppockets.strongbox.used` = "The strongbox keeps your finds safe."
  - Outside a run: an actionbar line `deeppockets.strongbox.no_run` = "Only works during a run".
- **On login:** if `take(uuid)` and `Runs.inRun(p)`, then `Storage.promote(p)`. If not in a run, the entry is dropped
  (taken).
- Without EG loaded: the strongbox promotes only the clicker.

- [ ] **Step 1: Write failing tests.**
  - `takeIsTrueOnce`
  - `unknownIsFalse`
  - `saveLoadRoundTrip`
- [ ] **Step 2: Run.** Expected: compile failure. **Step 3: Implement.** **Step 4: Run.** Expected: all pass.
- [ ] **Step 5: Block, assets and wiring** as above.
- [ ] **Step 6: Verify in game** (coop-run):
  - Both players have Temporary items. Dev clicks. Expected: both players' Temporary are in Safe and the block is gone.
  - With Friend offline: Friend logs in and gets it.
  - Clicking at the base gives the actionbar message.
- [ ] **Step 7: Commit** "Strongbox: moves the whole party's Temporary into Safe".

### Task 8: DP always sorted, and Safe reward tables

**Files:**
- Create: `core/SortOrder.java` (pure), `src/test/java/com/deeppockets/core/SortOrderTest.java`,
  `ItemGroups.java` (Minecraft side: `Group of(ItemStack)`)
- Modify:
  - `StackList.java`: `sort(Comparator<Entry<K>>)`, called after every change to the list
  - `Storage.java`: sort after every change, in `changed(p)`
  - `Events.onOpen`: skip marking containers whose loot table is in config `safeLootTables`
  - `Config` (new DP common config): `safeLootTables`, default `["exampledungeon:chests/challenge"]`
  - `README.md`

**Interfaces:**
- `enum Group { WEAPON, ARMOUR, TOOL, AMMO, FOOD, POTION, CHARM, MATERIAL, BLOCK, OTHER }`, in that order.
- `SortOrder.compare(Group ga, String nameA, int wornA, Group gb, String nameB, int wornB)`:
  - first by group ordinal
  - then case-insensitive name
  - then **higher** `worn` (damage) first
- `ItemGroups.of(stack)`, the item's group:

  | Group | Items |
  |---|---|
  | WEAPON | SwordItem, AxeItem, TridentItem, ProjectileWeaponItem (bow/crossbow), any Truly Modular item whose id path or type is a weapon |
  | ARMOUR | ArmorItem, ShieldItem, ElytraItem |
  | TOOL | DiggerItem (non-axe), ShearsItem, FishingRodItem, FlintAndSteelItem |
  | AMMO | `#minecraft:arrows`, FireworkRocketItem |
  | FOOD | `isEdible()` |
  | POTION | PotionItem (all kinds) |
  | CHARM | has a Curios slot tag (`#curios:*`) |
  | MATERIAL | `#forge:ingots`, `#forge:gems`, `#forge:raw_materials`, `#forge:nuggets`, `#forge:dusts`, `#forge:rods`, string, leather, flint, bone, feather, gunpowder, blaze rod, slime ball, ender pearl, other non-block items |
  | BLOCK | BlockItem |
  | OTHER | anything left |

  The MATERIAL vs OTHER split for non-block items: anything that's a crafting ingredient lands in MATERIAL. Use the
  explicit list plus those tags. Everything else that isn't a BlockItem goes to OTHER.

- [ ] **Step 1: Write failing tests** in `SortOrderTest`:
  - `groupsComeInOrder`: WEAPON before BLOCK
  - `sameGroupByName`: "Apple" before "bread", case-insensitive
  - `sameNameMostWornFirst`: worn 90 before worn 10
  - `equalIsZero`
- [ ] **Step 2: Run.** Expected: compile failure. **Step 3: Implement.** **Step 4: Run.** Expected: all pass.
- [ ] **Step 5: Wire in.**
  - Sort the server lists in `Storage.changed`, so sync packets carry sorted lists and click indices match.
  - Check `ClickPacket` still finds entries: it re-finds by key via `Storage.find`.
- [ ] **Step 6: Verify in game:**
  - Fill Safe with mixed items. Expected: grouped as in the table, A–Z, the most worn sword first.
  - Click-take an item still takes the one under the mouse.
- [ ] **Step 7: Commit** "Pockets are always sorted; challenge rewards go straight to Safe". Bump
  `mod_version=1.4.0` (the Deep Pockets release happens in Task 14).

### Task 9: Sturdy Anvils: Everlasting Seal

**Files:**
- Modify: `/home/user/sturdy-anvils-1.20.1/src/main/java/com/sturdyanvils/SturdyAnvils.java`: register the item and
  handle `AnvilUpdateEvent`
- Create:
  - `src/main/java/com/sturdyanvils/SealRules.java` (pure) + `src/test/java/com/sturdyanvils/SealRulesTest.java`
  - `data/sturdyanvils/recipes/everlasting_seal.json`: shapeless, nether star + gold ingot → 1
  - item model, texture `textures/item/everlasting_seal.png` (16×16, gold seal with a purple star), lang
- Modify: `build.gradle`: add JUnit (copy the setup from deep-pockets); `gradle.properties` → `1.1.0`; `README.md`

**Interfaces:**
- `SealRules.canSeal(boolean damageable, boolean alreadyUnbreakable)`: `damageable && !alreadyUnbreakable`.
- **Output:** a copy of the left item with `Unbreakable: 1b`, damage set to 0. Cost 1, material cost 1.
- **Truly Modular:** if miapi items ignore `Unbreakable`, add a `LivingEntityUseItemEvent`-independent guard: cancel
  durability loss for stacks with `Unbreakable`, via the miapi durability hook if one exists, else a mixin on
  `ItemStack.hurt` that returns early when the tag is set. Record which one was needed as a ruling.

- [ ] **Step 1: Write failing tests.**
  - `sealsDamageable`
  - `refusesUndamageable`
  - `refusesAlreadyUnbreakable`
- [ ] **Step 2: Run.** Expected: compile failure (and JUnit set up).
- [ ] **Step 3: Implement.** **Step 4: Run.** Expected: all pass.
- [ ] **Step 5: Item, recipe, anvil handler and assets.**
- [ ] **Step 6: Verify in game:**
  - Craft the seal. A damaged iron sword plus the seal: full durability, "Unbreakable", costs 1 level.
  - Use it for 50 hits: no wear.
  - Repeat with a Truly Modular sword and a bow: no wear.
  - A stick or ring in the left slot gives no output.
- [ ] **Step 7: Commit** "1.1.0: Everlasting Seal makes gear unbreakable".

### Task 10: Dungeon Orbs (new mod)

**Files:**
- Create `/home/user/dungeon-orbs-1.20.1` by copying the sturdy-anvils project layout:
  - gradle wrapper, `build.gradle` with JUnit, `settings.gradle`
  - `gradle.properties`: `mod_id=dungeonorbs`, `mod_name=Dungeon Orbs`, `mod_version=1.0.0`
  - `git init`
- `src/main/java/com/dungeonorbs/`:
  - `DungeonOrbs.java`: mod, entity type registration, events
  - `OrbEntity.java`: extends `Entity`; synced `kind`; moves like `ExperienceOrb` (attraction within 8 blocks); used on
    touch; `age` limit
  - `OrbRules.java`: pure
  - `Config.java`
  - `client/OrbRenderer.java`: billboard sprite like the XP orb renderer, tinted per kind
- `src/test/java/com/dungeonorbs/OrbRulesTest.java`
- assets: `textures/entity/orb.png` (white glowing orb, tinted at render), lang. `README.md`.
- `build.gradle`: compile-only Mana Bar (the jar from the test env's maven path). Mana is used through
  `com.manabar.Mana.add(Player, double)` only when `ModList.get().isLoaded("manabar")`.

**Interfaces:**
- `enum Kind { HEALTH, MANA, BUFF }`
- `OrbRules.pick(double roll, double health, double mana, double buff, boolean manaAvailable)` returns a `Kind` or
  null:
  - health covers `[0, health)`
  - mana covers `[health, health+mana)`, but only if `manaAvailable`, else null
  - buff covers the next `buff`
  - null after that
- **Config:**

  | Key | Default |
  |---|---|
  | `healthChance` | 0.08 |
  | `manaChance` | 0.06 |
  | `buffChance` | 0.03 |
  | `healAmount` | 6.0 |
  | `manaAmount` | 40.0 |
  | `buffSeconds` | 20 |
  | `lifetimeSeconds` | 30 |
  | `dimensions` | `["endlessgeneration:dungeon"]` |

- **Drops:** on `LivingDeathEvent`, if the mob is in a listed dimension, was killed by a player (source entity is a
  Player) and isn't flagged as a spawner mob, roll once and spawn at most one orb.
  - Spawner flag: the mod's own `dungeonorbs_spawner`, set on `MobSpawnEvent.FinalizeSpawn` with SPAWNER. This keeps
    it working without EG.
- **Effects:**

  | Orb | Effect |
  |---|---|
  | HEALTH | `heal(healAmount)` |
  | MANA | `Mana.add(p, manaAmount)` |
  | BUFF | random Strength I or Speed I for `buffSeconds` |

  Colours: red, blue, gold. Pickup sound: XP orb pickup, at a higher pitch.

- [ ] **Step 1: Write failing tests:**
  - `healthFirst`: roll 0.05 → HEALTH
  - `manaNext`: roll 0.10 → MANA
  - `manaSkippedWithoutManaBar`: roll 0.10, `manaAvailable=false` → null
  - `buffAfter`: roll 0.15 → BUFF
  - `nothingMostly`: roll 0.5 → null
- [ ] **Step 2: Run.** Expected: compile failure. **Step 3: Implement.** **Step 4: Run.** Expected: all pass.
- [ ] **Step 5: Entity, renderer, events and assets.** `OrbEntity` saves `kind` and `age`. Clients render it with the
  tint.
- [ ] **Step 6: Verify in game.** Add the jar to the test env as a new maven dependency in `$S/wltm/build.gradle`.
  - Set `healthChance=1.0` in config. Kill a zombie in a run with health missing. Expected: a red orb floats to you and
    heals 3 hearts.
  - The same with mana and buff.
  - Kill a mob at the base (a different dimension): no orb.
  - A mob from a spawner: no orb.
  - An orb left alone vanishes after 30 s.
  - Restore the default config afterwards.
- [ ] **Step 7: Commit** "Dungeon Orbs 1.0.0: health, mana and buff orbs from dungeon mobs". Copy the project into the
  modpack as folder `dungeon-orbs` (Task 14).

### Task 11: Example dungeon loot tables

**Files** (all under `/home/user/dungeon-crawler-modpack/example-dungeon/`):
- Modify:
  - `kubejs/data/exampledungeon/loot_tables/chests/supplies.json`, `library.json`, `armory.json`
  - `tools/test_loot.py`
- Create:
  - `kubejs/data/exampledungeon/loot_tables/chests/challenge.json`, `nether.json`
  - mob overrides in `kubejs/data/minecraft/loot_tables/entities/`: `zombie.json`, `husk.json`, `drowned.json`,
    `zombie_villager.json`, `spider.json`, `cave_spider.json`, `wither_skeleton.json`, `skeleton.json`, `stray.json`,
    `creeper.json`, `blaze.json`, `magma_cube.json`, `zombified_piglin.json`, `evoker.json`; extend `vindicator.json`

**Interfaces:**
- **Charm pools:** the same 20 `manacharms:*` entries as the existing `vault.json` charm pool. Chance of any charm:
  supplies 12%, library 15%, armory 30% (raised from 16%), challenge 40%, nether 30%.
- **Mob tables:** start from the vanilla 1.20.1 tables, then:
  - remove rotten flesh (zombie, husk, drowned, zombie villager), carrot and potato (zombie and its variants' rare
    pool), spider eye (spider, cave spider), wither skeleton skull
  - add a `bonus` pool with conditions `killed_by_player` + "not from a spawner" (Task 5's NBT condition) and a 10%
    `random_chance`:
    - iron ingot weight 40, gold ingot 25, emerald 15, diamond 8 (quality 4)
    - enchanted book (`enchant_randomly`) 6
    - ring/charm 5 (nested pool of the 20, equal)
    - crying obsidian 1

    These give about 2% book, 1.5% charm and 1% crying obsidian per kill.
- **Challenge table:** vault-like items (diamonds, emeralds, netherite scrap, enchanted books, a smithing template
  sometimes) plus the charm pool at 40%.
- **Nether table:** blaze rods 2–5, nether quartz 3–8, gold ingots 1–3, gold nuggets 4–10, magma blocks 1–3,
  netherite scrap 5%, charm pool at 30%.

- [ ] **Step 1: Write failing tests** in `tools/test_loot.py`:
  - `test_charm_chances`: computed chance of ≥1 charm per table ≈ supplies 0.12, library 0.15, armory 0.30,
    challenge 0.40, nether 0.30, all ±0.02
  - `test_junk_removed`: no entity table under `kubejs/data/minecraft/loot_tables/entities` names rotten_flesh,
    spider_eye, carrot, potato or wither_skeleton_skull
  - `test_bonus_pool_present`: each overridden mob table has a pool with `killed_by_player` and the spawner condition
  - `test_every_charm_is_as_likely_as_the_others` must still pass for every table
- [ ] **Step 2: Run** `python3 tools/test_loot.py`. Expected: the new tests fail.
- [ ] **Step 3: Write the JSON.**
- [ ] **Step 4: Run** the tests. Expected: all pass.
- [ ] **Step 5: Verify in game:** `/reload`. Kill 20 zombies: no rotten flesh. Kill a few spiders: string only.
- [ ] **Step 6: Commit** "Loot: more rings and charms, no junk mob drops, bonus drops, challenge and nether tables".

### Task 12: Example dungeon rooms

**Files:**
- Modify: `example-dungeon/tools/make_rooms.py`, the generated room files under `kubejs/data/endlessgeneration/...`,
  `kubejs/data/lockedblocks/tags/blocks/breakable.json`, `README.md`

**Interfaces:**
- Consumes:
  - `deeppockets:strongbox` (Task 7)
  - the challenge start block `minecraft:polished_blackstone_pressure_plate` and the reward marker `minecraft:lodestone`
    (Task 4)
  - loot tables `challenge` and `nether` (Task 11)

- [ ] **Step 1: Boss arena light.** Add `minecraft:light` blocks at level 15 in a grid every 4 blocks, 1 below the
  ceiling, plus the existing shroomlights.
- [ ] **Step 2: Rest room.** Put `deeppockets:strongbox` next to the campfire in `rest_campfire`.
- [ ] **Step 3: Mine.**
  - Rebuild `room_mine`: walls are a single layer of stone over deepslate.
  - 10 ore positions are processed by the existing `weighted_replace` processor, retuned to: coal 15, iron 30, gold
    20, diamond 10, emerald 10, copper 15, and crying obsidian 3 from floor 3. Use the min-floor approach the
    processor already supports, or a separate `room_f3_mine` copy if it doesn't.
  - Timing check: clear with an iron pickaxe in about 20 s.
- [ ] **Step 4: Challenge room** `room_challenge`, 1 chunk, from floor 1:
  - start plate in the middle, lodestone reward marker against the back wall
  - open floor, lit (glowstone grid)
  - weight like `loot_vault`
- [ ] **Step 5: Nether room** `room_f3_nether`, 2×2 chunks:
  - nether brick fortress: walls, a bridge with fences over a fenced lava moat, netherrack and magma patches, soul sand
    with soul fire
  - glowstone and shroomlight ceiling grid
  - blaze `minecraft:spawner` on a raised platform in the middle
  - mobs: 2–3 wither skeletons (chance 0.6–1.0), 2 magma cubes (0.6), zombified piglin (0.3)
  - one chest with the `nether` table
  - weight like `loot_vault`
- [ ] **Step 6:** Add `minecraft:spawner` to Locked Blocks' `breakable.json`.
- [ ] **Step 7: Run** `python3 tools/make_rooms.py`. Expected: the new and changed room files are written.
- [ ] **Step 8: Verify in game.** Copy kubejs into the test instance and reopen the world.
  - Boss room: bright.
  - Rest room: has a strongbox.
  - Mine: about 10 ores, quick.
  - Challenge room: plays through (Task 4, step 6).
  - Nether room: blazes spawn even with `doMobSpawning false`, and the spawner can be broken.
- [ ] **Step 9: README.** Update the room table (mine, challenge, nether, rest), the mob drops line and the charm odds.
- [ ] **Step 10: Commit** "Rooms: bright boss arena, strongbox, quick mine, challenge room, nether fortress".

### Task 13: Cross-check before release

- [ ] **Step 1: Full playthrough in coop-run** with all new jars:
  - start on floor 1, open a library (light OK)
  - drop and pick up, mine
  - challenge room, strongbox
  - boss on floor 1 is beatable with starter-level gear
  - go down, die on floor 2: thrown trident returned, Temporary halved
- [ ] **Step 2: Unit tests:**
  - `./gradlew test` in EG, DP, Sturdy Anvils and Orbs
  - `python3 tools/test_loot.py`

  Expected: all green.

### Task 14: Release everything

- [ ] **Step 1: Mirror each standalone repo into the modpack:**
  `git ls-files | tar -cf - -T - | tar -xf - -C $M/<folder>` for `quick-loot`, `endless-generation`, `deep-pockets`,
  `sturdy-anvils` and `dungeon-orbs` (new folder).
- [ ] **Step 2: Release notes:**
  - `release-notes/quick-loot-1.0.4.md`
  - `release-notes/endless-generation-1.16.0.md`
  - `release-notes/deep-pockets-1.4.0.md`
  - `release-notes/sturdy-anvils-1.1.0.md`
  - `release-notes/dungeon-orbs-1.0.0.md`
  - `release-notes/example-dungeon-1.0.22.md`

  Plain player-facing bullets, like the existing notes. The example dungeon notes need EG 1.16.0, DP 1.4.0 and Dungeon
  Orbs 1.0.0.
- [ ] **Step 3: Root README:** add Dungeon Orbs to the mod table; update the Sturdy Anvils and Deep Pockets lines.
- [ ] **Step 4: Push main.** Wait for CI with an until-loop on the run's status. Expected: `completed:success`.
- [ ] **Step 5: Check the releases.** For each release: download its asset through the REST asset endpoint, check its
  version (in `mods.toml`) and do a clean-clone build. The world and kubejs zips must be byte-identical to the repo.
- [ ] **Step 6: Download page:**
  - upload each zipped jar (`zip -q -X`) to artifact `0407002e-74b5-434a-93e4-b4a1e3950c48`
  - `edit_version` from the current base version to update each card: data-url, description line, file name and size,
    Jar SHA-256
  - add a new card for Dungeon Orbs, copying the Sturdy Anvils card's layout
  - apply the same edits to `$S/dl1201/page/index.html`
- [ ] **Step 7: Updater and mrpack maker:** confirm they pick up `dungeon-orbs` releases with no code change (they read
  releases by folder name). If either has a hard-coded mod list, add `dungeon-orbs` with a test.
