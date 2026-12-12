# Dungeon Skills Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A permanent class/subclass tree and per-run class and subclass trees, built on Pufferfish's Skills, with the
dungeon rules done by a small add-on mod.

**Architecture:**
- **EG 1.10.0** posts a cancellable `DungeonRunEvent.Starting` before a run starts.
- **Dungeon Skills** is a new Forge mod:
  - `core/` is plain Java with JUnit tests: picks, visibility, XP, damage kinds, floor points, weapon matching.
  - Glue classes turn Pufferfish API calls and Forge events into calls on that core.
- **The trees** are JSON in the example dungeon's `kubejs/data/dungeonskills/puffish_skills/`. A Python script
  generates them from a compact table.

**Tech Stack:**
- Forge 1.20.1-47.4.29, ModDevGradle legacyforge 2.0.149, Java 17, JUnit 5
- Pufferfish's Skills 0.19.2 (Forge, `puffish_skills-0.19.2-1.20-forge.jar`)
- EG 1.10.0
- Modular Item API 1.1.49 (compile only)
- Python 3 for the tree generator

**Spec:** `docs/superpowers/specs/2026-12-12-dungeon-skills-design.md`

## Global Constraints
- Category ids:
  - `dungeonskills:permanent`, `dungeonskills:tank`, `dungeonskills:rogue`, `dungeonskills:bulwark`,
    `dungeonskills:shadow`, `dungeonskills:archer`, `dungeonskills:wizard`
  - Archer and Wizard are one tree each, shared by both classes.
- Permanent skill ids that pick a class: `tank`, `rogue`, `tank_bulwark`, `tank_archer`, `tank_wizard`, `rogue_shadow`,
  `rogue_archer`, `rogue_wizard`.
- Copy, exactly:
  - "Pick your class and subclass first: press K"
  - "Not everyone has picked a class and subclass: %s (press K)" (names joined with ", ")
  - "Respec costs 16 emeralds"
- Respec cost is 16 emeralds (config `respecCost`). Floor boss XP = 10 × max health. The XP-bonus perk is +10% per step.
- Mod id `dungeonskills`, package `com.dungeonskills`, version 1.0.0, repo `/home/user/dungeon-skills-1.20.1`, mirrored to
  `dungeon-crawler-modpack/dungeon-skills/`.
- Commits:
  - author `-c user.name=JLMJLMJLM14159 -c user.email=JLMJLMJLM14159@users.noreply.github.com`
  - messages end with the Co-Authored-By and Claude-Session lines
- Each release gets `release-notes/<folder>-<version>.md`, then an update to the download page.

## Deviations from the spec's wording (same behaviour, simpler)
- **2 starting points:** Pufferfish's category option `"starting_points": 2` on the permanent tree, instead of add-on
  code.
- **Class choice:** read from the unlocked permanent skill ids (fixed list above), using Pufferfish's
  skill-unlock and skill-lock events. There's no `dungeonskills:class` reward.
- **XP:** the add-on adds it straight to each tree with `Experience.addTotal`. There are no registered XP sources, and the
  trees' `experience.json` hold only the level curve with an empty `sources` list.
- **Respec emeralds:** taken from the normal inventory slots (with Deep Pockets: the hotbar and offhand). Emeralds kept
  in Deep Pockets' storage don't count, and the message says so: "Respec costs 16 emeralds (from your hotbar)".
- **EG internals:** Dungeon Skills reads runs, members and boss mob UUIDs through EG's `DungeonData`/`Run`, as Deep
  Pockets does. EG only gains the `Starting` event.

## Review Focus
1. **Respawn:** after dying in co-op, the player's temporary trees and permanent points must survive the respawn.
   Points live in Pufferfish data and deepest floors in SavedData, never in `getPersistentData`. The test is in Task 5.
2. **Overkill damage:** one hit of 40 on a mob with 3 health left gives 3 XP, not 40. The test is in Task 3.
3. **Thrown potions and thorns:** these give no Wizard or melee XP. Only player attacks are melee, and magic counts only
   when the direct source is the player. The test is in Task 3.
4. **Clearing a floor you'd already beaten:** starting from a Waystone on floor 5 and clearing floor 5 gives 1 point when
   the deepest was 3. Clearing floor 2 later gives 0. The test is in Task 4.
5. **A co-op member with no picks:** the leader's start is refused even if the leader has picked. The refusal names only
   the members who haven't picked. The test is in Task 2.

---

### Task 1: EG 1.10.0, the cancellable `Starting` event

**Files:**
- Modify: `/home/user/endless-generation-1.20.1/src/main/java/com/endlessgeneration/api/DungeonRunEvent.java`
- Modify: `/home/user/endless-generation-1.20.1/src/main/java/com/endlessgeneration/DungeonEvents.java` (`start()`)
- Modify: `gradle.properties` (`mod_version=1.10.0`), `README.md` (the add-on events section)
- Test: `src/test/java/com/endlessgeneration/StartingEventTest.java`

**Interfaces:**
- Produces:
  - `@Cancelable public static class DungeonRunEvent.Starting extends DungeonRunEvent`, with:
    - `Starting(ServerPlayer leader, int floor, List<ServerPlayer> players)`
    - `List<ServerPlayer> getPlayers()`
    - `void refuse(Component message)`: sets the message and cancels
    - `@Nullable Component getMessage()`
  - The jar `endlessgeneration-1.20.1-1.10.0.jar`

- [ ] **Step 1: Write the failing test.** `refuseCancelsWithMessage`:
  - `new Starting(null, 1, List.of())` is not canceled at first.
  - After `refuse(Component.literal("x"))`: `isCanceled()` is true and `getMessage().getString()` is `"x"`.
- [ ] **Step 2:** Run `./gradlew test --tests '*StartingEventTest*'`. Expected: compile FAIL, because `Starting` doesn't
  exist yet.
- [ ] **Step 3: Implement `Starting`.** In `start()`, right after the `others` list is built and before the areas are
  cleared:
  - build `everyone` (the leader first)
  - post `new Starting(player, Checkpoints.startFloor(data.checkpoint(player.getUUID())), everyone)`
  - if it was canceled: `sendFailure(message)` and `return 0`

  Move the existing `everyone` construction up so it's built once.
- [ ] **Step 4:** Run `./gradlew test`. Expected: all tests PASS (the existing Checkpoints, PartyBook and RoomRules tests
  and the new one).
- [ ] **Step 5:** Run `./gradlew build`. Copy the jar and a pom into `libs/maven/com/endlessgeneration/endlessgeneration/1.20.1-1.10.0/`
  of the new mod (Task 2) and of the test environment.
- [ ] **Step 6: Commit** to the EG repo: "1.10.0: Starting event (cancellable) for add-ons". Mirror the source into
  `dungeon-crawler-modpack/endless-generation/` and add `release-notes/endless-generation-1.10.0.md`. The modpack commit
  is done in Task 8.

### Task 2: Dungeon Skills scaffold and class picks

**Files:**
- Create the repo `/home/user/dungeon-skills-1.20.1`, copying the build setup from `deep-pockets-1.20.1`:
  - `build.gradle`, `settings.gradle`, `gradle.properties`, gradle wrapper, `src/main/templates/META-INF/mods.toml`
  - `mods.toml` makes `puffish_skills` (`[0.19,)`) and `endlessgeneration` (`[1.10.0,)`) required dependencies
  - in `build.gradle`, use the dependencies below and drop the mixin block
  - `libs/maven` holds the EG 1.10.0 jar. Pufferfish comes from the Modrinth maven (project `skills`, version id
    `zfbPzmtb` = 0.19.2 Forge)
- Create: `src/main/java/com/dungeonskills/DungeonSkills.java` (the `@Mod` entry point; registers listeners)
- Create: `src/main/java/com/dungeonskills/core/Picks.java`
- Test: `src/test/java/com/dungeonskills/core/PicksTest.java`

**Dependencies:**
```
modImplementation 'maven.modrinth:skills:zfbPzmtb'
modCompileOnly 'com.endlessgeneration:endlessgeneration:1.20.1-1.10.0'
modCompileOnly 'maven.modrinth:modular-item-api:1.1.49-1.20.1-neoforge'   (modrinth maven, as in workbench-steps)
```
Use `modImplementation` for EG too, so dev runs have it.

**Interfaces:**
- Produces:
  - `enum Picks.ClassPick { TANK, ROGUE }`
  - `enum Picks.SubPick { BULWARK, SHADOW, ARCHER, WIZARD }`
  - `record Picks.Choice(@Nullable ClassPick cls, @Nullable SubPick sub) { boolean complete(); }`
  - `static Choice Picks.from(Set<String> unlockedPermanentSkillIds)`
  - `static Set<String> Picks.visibleTrees(Choice c)`: category paths, e.g. `"tank"`, `"bulwark"`
  - `static final List<String> Picks.TEMP_TREES = List.of("tank","rogue","bulwark","shadow","archer","wizard")`
  - `static List<String> Picks.missing(Map<String, Choice> byName)`: the names whose choice isn't complete, in map
    iteration order (callers pass a `LinkedHashMap`, leader first)

- [ ] **Step 1: Write the failing tests:**
  - `nothingPicked`: `from(Set.of())` gives `Choice(null, null)`, `complete()` is false, and `visibleTrees` is empty.
  - `tankBulwark`: `from(Set.of("tank","tank_bulwark","perk_health_1"))` gives `Choice(TANK, BULWARK)`, and
    `visibleTrees` is `{"tank","bulwark"}`.
  - `rogueArcherSharesArcherTree`: `from(Set.of("rogue","rogue_archer"))` has visible `{"rogue","archer"}`.
    `from(Set.of("tank","tank_archer"))` has visible `{"tank","archer"}`.
  - `classOnlyIsIncomplete`: `from(Set.of("rogue"))` has `complete()` false and visible `{"rogue"}`.
  - `missingNamesOnlyThoseWithoutPicks`: from `{Leader: complete, Alex: Choice(TANK,null), Sam: Choice(null,null)}` the
    result is `["Alex","Sam"]`.
- [ ] **Step 2:** Run `./gradlew test`. Expected: compile FAIL.
- [ ] **Step 3: Implement `Picks`.** `rogue_wizard` and `tank_wizard` both give `WIZARD`.
- [ ] **Step 4:** Run `./gradlew test`. Expected: 5 PASS.
- [ ] **Step 5: Commit**: "Scaffold; class and subclass picks".

### Task 3: XP rules

**Files:**
- Create: `src/main/java/com/dungeonskills/core/Xp.java`
- Test: `src/test/java/com/dungeonskills/core/XpTest.java`

**Interfaces:**
- Produces:
  - `enum Xp.Kind { MELEE, RANGED, MAGIC, NONE }`
  - `static Kind Xp.classify(boolean playerAttack, boolean projectile, boolean magic, boolean directIsAttacker)`
  - `static int Xp.kill(float maxHealth, boolean boss, double bonus)`: `round(maxHealth × (boss ? 10 : 1) × (1 + bonus))`
  - `static int Xp.damage(float dealt, float healthBefore, double bonus)`: `round(min(dealt, healthBefore) × (1 + bonus))`
  - `static Kind Xp.kindFor(Picks.SubPick sub)`: BULWARK and SHADOW give MELEE, ARCHER gives RANGED, WIZARD gives MAGIC

- [ ] **Step 1: Write the failing tests:**
  - `meleeIsPlayerAttack`: `classify(true,false,false,true)` is MELEE.
  - `arrowIsRanged`: `classify(false,true,false,false)` is RANGED.
  - `charmIsMagic`: `classify(false,false,true,true)` is MAGIC.
  - `thrownPotionIsNothing`: `classify(false,false,true,false)` is NONE.
  - `thornsIsNothing`: `classify(false,false,false,true)` is NONE.
  - `killXp`: `kill(20,false,0)` is 20, `kill(200,true,0)` is 2000, and `kill(20,false,0.3)` is 26.
  - `overkillCapped`: `damage(40,3,0)` is 3, and `damage(5.4f,20,0)` is 5.
  - `kindForSub`: SHADOW gives MELEE, ARCHER gives RANGED, WIZARD gives MAGIC.
- [ ] **Step 2:** Run the tests. Expected: FAIL (no `Xp`).
- [ ] **Step 3: Implement `Xp`.**
- [ ] **Step 4:** Run `./gradlew test`. Expected: all PASS.
- [ ] **Step 5: Commit**: "XP rules".

### Task 4: Floor points, reset reasons, weapon matching

**Files:**
- Create: `core/FloorPoints.java`, `core/Resets.java`, `core/WeaponMatch.java`
- Test: `core/FloorPointsTest.java`, `core/ResetsTest.java`, `core/WeaponMatchTest.java`

**Interfaces:**
- Produces:
  - `static boolean FloorPoints.earns(int deepestCleared, int clearedFloor)`: `clearedFloor > deepestCleared`
  - `static boolean Resets.resetsOn(String leftReason)`: true for GAVE_UP, KICKED, LEFT_PARTY, LEFT_DUNGEON and
    RUN_OVER. It takes the enum `name()`, so `core` doesn't depend on EG.
  - `static boolean WeaponMatch.matches(List<String> weapons, Set<String> moduleNames, Set<String> itemTags)`:
    - an entry starting with `#` matches an item tag id (`"#minecraft:bows"` matches `"minecraft:bows"`)
    - any other entry `w` matches a module named `w` or `"blade_" + w`

- [ ] **Step 1: Write the failing tests:**
  - `firstClearEarns`: `earns(0,1)` is true.
  - `waystoneSkipEarnsOnce`: `earns(3,5)` is true, and `earns(5,2)` is false.
  - `repeatFloorNoPoint`: `earns(4,4)` is false.
  - `allLeaveReasonsReset`: every reason name above gives true, and `"DIED"` gives false.
  - `greatswordMatches`: `matches(List.of("greatsword","zweiheander"), Set.of("handle_normal","blade_greatsword"), Set.of())`
    is true.
  - `fullModuleNameMatches`: `matches(List.of("blade_katana"), Set.of("blade_katana"), Set.of())` is true.
  - `swordIsNotGreatsword`: `matches(List.of("greatsword"), Set.of("blade_sword"), Set.of())` is false.
  - `tagMatches`: `matches(List.of("#minecraft:bows"), Set.of(), Set.of("minecraft:bows"))` is true.
  - `emptyHand`: `matches(List.of("greatsword"), Set.of(), Set.of())` is false.
- [ ] **Step 2:** Run the tests. Expected: FAIL.
- [ ] **Step 3: Implement the three classes.**
- [ ] **Step 4:** Run `./gradlew test`. Expected: all PASS.
- [ ] **Step 5: Commit**: "Floor points, reset reasons, weapon matching".

### Task 5: Pufferfish and EG glue (visibility, start check, resets, points)

**Files:**
- Create: `src/main/java/com/dungeonskills/Trees.java`, the Pufferfish wrapper. All methods are static and take a
  `ServerPlayer`:
  - `Picks.Choice choice(p)`: from `getCategory(permanent).streamUnlockedSkills(p)` ids
  - `void sync(p)`: unlocks the categories in `visibleTrees` and locks the other `TEMP_TREES`
  - `void resetTemp(p)`: for each of `TEMP_TREES`: `resetSkills`, `getExperience().setTotal(0)`,
    `setPoints(p, RUN_START, 0)`
  - `void addXp(p, String tree, int xp)`: only if that category is unlocked for `p`
  - `void addPermanentPoint(p)`: `addPoints(p, FLOORS, 1)`
  - Points sources: `RUN_START = dungeonskills:run_start` and `FLOORS = dungeonskills:floors`
- Create: `src/main/java/com/dungeonskills/SkillsData.java`. This is a `SavedData` on the overworld,
  `dungeonskills_data`, holding `Map<UUID,Integer> deepest`.
- Create: `src/main/java/com/dungeonskills/RunHooks.java`, which subscribes to:
  - `DungeonRunEvent.Starting`:
    - Build a `LinkedHashMap` of display name to `Trees.choice` (the leader first).
    - If `Picks.missing` isn't empty, refuse.
    - If only the leader is missing (solo or not), the refusal is "Pick your class and subclass first: press K".
    - Otherwise the leader gets the co-op message, and each missing member is sent the solo message.
  - `Entered`: `resetTemp`, then `setPoints(class tree, RUN_START, RunStartPoints.total(p))`, then `sync`.
  - `Left`: if `Resets.resetsOn(reason.name())`, call `resetTemp`.
  - `FloorCleared`: `cleared = floor - 1`. If `FloorPoints.earns(deepest, cleared)`, update deepest and call
    `addPermanentPoint`.
  - `PlayerLoggedInEvent`: `sync`.
  - `SkillsAPI.registerSkillUnlockEvent` / `registerSkillLockEvent` for the permanent category: `sync`.
- Create: `src/main/resources/assets/dungeonskills/lang/en_us.json`, with keys `dungeonskills.pick_first`,
  `dungeonskills.pick_first_party`, `dungeonskills.respec.cost`, `dungeonskills.respec.in_dungeon` and
  `dungeonskills.respec.done` (the copy is in Global Constraints and Task 7).

**Interfaces:**
- Consumes: Picks, FloorPoints and Resets (Tasks 2 and 4); `DungeonRunEvent.Starting` (Task 1).
- Produces: `Trees.*` as listed above; `RunStartPoints.total(ServerPlayer) -> int` (Task 6 provides it; create a stub
  that returns 0 here).

- [ ] **Step 1:** This task is glue with no new pure logic. Its behaviour is covered by the core tests and by in-game
  checks A–F in Task 8. Run `./gradlew test build`. Expected: PASS, and the jar builds.
- [ ] **Step 2: Respawn check (Review Focus 1).** Confirm by reading the code that nothing is stored in
  `getPersistentData()`: `grep -rn getPersistentData src/main` should print nothing.
- [ ] **Step 3: Commit**: "Trees follow your picks; start check; reset at run end; points for new deepest floors".

### Task 6: Rewards (XP bonus, run start points, weapon bonus) and XP events

**Files:**
- Create: `src/main/java/com/dungeonskills/rewards/XpBonusReward.java`, `RunStartPoints.java` (replaces the stub) and
  `WeaponAttributeReward.java`.
- Create: `src/main/java/com/dungeonskills/XpEvents.java`, which subscribes to:
  - `LivingDeathEvent`:
    - The killer is `source.getEntity()`, a `ServerPlayer`, and EG's inRun is true for them.
    - The victim isn't a player.
    - `boss` = the victim's UUID is in a boss room's `bossMobs` in the killer's run.
    - Every active member of the run gets `Xp.kill(maxHealth, boss, XpBonusReward.bonus(member))`, added to their
      class tree.
  - `LivingDamageEvent`:
    - The attacker is `source.getEntity()`, a `ServerPlayer` in a run.
    - Classify with:
      - `source.is(DamageTypes.PLAYER_ATTACK)`
      - `source.is(DamageTypeTags.IS_PROJECTILE)`
      - `source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)`
      - `source.getDirectEntity() == attacker`
    - If the kind equals `Xp.kindFor(choice.sub())`, add `Xp.damage(amount, victim.getHealth(), bonus)` to the
      subclass tree.
- Create: `src/main/java/com/dungeonskills/WeaponTicker.java`. It runs on `PlayerTickEvent` (server, END) every 10
  ticks, and also on `LivingEquipmentChangeEvent` for MAINHAND. For each live `WeaponAttributeReward` the player has:
  - work out the main-hand module names: if `ModList.isLoaded("miapi")`, use
    `ItemModule.getModules(stack).allSubModules()` mapped to `module.getName()`
  - work out the item's tag ids
  - add or remove a transient `AttributeModifier` with a fixed UUID per reward instance, using `WeaponMatch.matches`

**Reward registration** (in `DungeonSkills` setup, with `SkillsAPI.registerReward`):
- `dungeonskills:xp_bonus`:
  - data `{"percent": 10}`
  - `update(ctx)` stores `count` per player
  - `static double bonus(ServerPlayer)` = Σ over instances of count × percent / 100
- `dungeonskills:run_start_points`:
  - data `{"points": 1}`
  - same per-player count
  - `RunStartPoints.total(p)` = Σ count × points
- `dungeonskills:weapon_attribute`:
  - data `{"weapons": [...], "attribute": "minecraft:generic.attack_damage", "amount": 0.1, "operation": "multiply_base"}`
  - operation names are `addition`, `multiply_base` and `multiply_total`
  - `dispose` removes the modifiers it added from online players

**Interfaces:**
- Consumes: Xp and WeaponMatch (Tasks 3 and 4); `Trees.addXp`, `Trees.choice` (Task 5).
- Produces: the reward ids above, which the tree JSON in Task 7 uses.

- [ ] **Step 1:** Write the failing test `RewardSumsTest` in `core`, for a new pure helper
  `core/Sums.java: static double bonus(Collection<int[]> countAndPercent)` and
  `static int points(Collection<int[]> countAndPoints)`:
  - `bonus([[2,10],[1,10]])` is 0.3
  - `points([[1,1]])` is 1
  - `points([])` is 0
- [ ] **Step 2:** Run it. Expected: FAIL.
- [ ] **Step 3: Implement `Sums`, the three rewards (using `Sums`), XpEvents and WeaponTicker.**
- [ ] **Step 4:** Run `./gradlew test build`. Expected: PASS.
- [ ] **Step 5: Commit**: "Rewards: XP bonus, run start points, weapon bonus; XP from kills and damage".

### Task 7: `/respec` and the trees as data

**Files:**
- Create: `src/main/java/com/dungeonskills/Respec.java`:
  - registers `/respec` (permission level 0) on `RegisterCommandsEvent`
  - refused in a run or in the dungeon dimension: "You can only respec at the base"
  - counts `Items.EMERALD` across `player.getInventory()` (items and offhand)
  - with fewer than `respecCost`: "Respec costs 16 emeralds (from your hotbar)"
  - otherwise it removes them, calls `resetSkills` on the permanent tree, calls `Trees.sync`, and says "Your class and
    perks are reset: press K to pick again"
- Create: `src/main/java/com/dungeonskills/Config.java`, a server config with `respecCost` (default 16, range 0–640).
- Create: `dungeon-crawler-modpack/example-dungeon/tools/make_skills.py`. It writes
  `example-dungeon/kubejs/data/dungeonskills/puffish_skills/config.json` and
  `categories/<tree>/{category,definitions,skills,connections,experience}.json`.
  - Skills are laid out in rows going outward from the roots.
  - Each tier links to the one before with a normal connection.
  - It prints a skill count per tree.
- Test: `example-dungeon/tools/test_make_skills.py`

**The trees** (`name tiers × effect`; tiers are separate skills chained in a line):
- **permanent**:
  - `"starting_points": 2`, `"exclusive_root": true`
  - roots `tank` and `rogue`
  - subclass skills under each class root, joined to each other by exclusive connections:
    - `tank_bulwark`, `tank_archer`, `tank_wizard`
    - `rogue_shadow`, `rogue_archer`, `rogue_wizard`
  - perks, each hanging off both class roots:
    - Vitality 5 × +2 max health
    - Quick Study 3 × `xp_bonus` 10
    - Head Start 2 × `run_start_points` 1
  - 18 skills in total
- **tank** (experience curve below):
  - Toughness 4 × +1 armor
  - Iron Hide 3 × +1 armor toughness
  - Heavy Hands 3 × +5% attack damage (multiply_base)
  - Big Swings 2 × `weapon_attribute` greatsword/zweiheander/longsword +10% attack damage
  - Stand Firm 2 × +0.2 knockback resistance
  - Last Stand 1 × +4 max health
  - 15 skills
- **rogue**:
  - Fleet 4 × +4% movement speed
  - Quick Hands 3 × +5% attack speed
  - Sharp Edge 3 × +4% attack damage
  - Duelist 2 × `weapon_attribute` dagger/rapier/katana/sickle +10% attack damage
  - Evasion 2 × +1 armor
  - Second Wind 1 × +2 max health
  - 15 skills
- **bulwark**:
  - Shield Wall 4 × +1 armor
  - Juggernaut 3 × +0.1 knockback resistance
  - Crusher 4 × +4% attack damage
  - Polearms 2 × `weapon_attribute` spear/trident +10% attack damage
  - Fortress 3 × +2 max health
  - 16 skills
- **shadow**:
  - Assassin 4 × +5% attack damage
  - Blur 4 × +3% movement speed
  - Flurry 3 × +5% attack speed
  - Reaper 2 × `weapon_attribute` scythe/sickle/throwing_knife +10% attack damage
  - Slip Away 3 × +1 max health
  - 16 skills
- **archer**:
  - Steady Aim 4 × `weapon_attribute` `#minecraft:bows` +5% attack damage
  - Crossbowman 3 × `weapon_attribute` `#forge:tools/crossbows` +5% attack damage
  - Light Feet 4 × +3% movement speed
  - Quick Draw 3 × +4% attack speed
  - Hardy 2 × +2 max health
  - 16 skills
- **wizard** (Mana Bar attributes):
  - Deep Well 4 × +10 max mana
  - Flow 4 × +10% mana regen
  - Focus 3 × +4% attack damage
  - Warding 3 × +1 armor
  - Hardy 2 × +2 max health
  - 16 skills
  - Use the exact attribute ids from `mana-bar-1.20.1/src/main/java/**/ManaAttributes*`.
- **Experience** (the 6 temporary trees):
  - `"experience_per_level": {"type": "expression", "data": {"expression": "40 + 25 * level"}}`
  - `"level_limit": 20`
  - `"sources": []`
  - `category.json` has `"unlocked_by_default": false`
  - The curve is a starting point, checked in Task 8: about 13 levels on a floor-10 run, which is two thirds of a
    tree.

- [ ] **Step 1: Write the failing tests**, in `test_make_skills.py`, running the generator into a temp dir:
  - `test_seven_trees`
  - `test_counts`: permanent 18, the others 15 to 20
  - `test_permanent_exclusive`: each subclass trio is pairwise joined by exclusive connections, and `exclusive_root` is
    true
  - `test_temp_trees_hidden`: `unlocked_by_default` is false for all 6
  - `test_reward_ids_known`: every reward type is in {`puffish_skills:attribute`, `dungeonskills:xp_bonus`,
    `dungeonskills:run_start_points`, `dungeonskills:weapon_attribute`}
- [ ] **Step 2:** Run `python3 -m unittest example-dungeon/tools/test_make_skills.py`. Expected: FAIL (no script).
- [ ] **Step 3: Implement `make_skills.py`.** Run it to write the files into `example-dungeon/kubejs/...`.
- [ ] **Step 4:** Run the tests again. Expected: PASS. Run `./gradlew build` for the mod with `Respec`. Expected: success.
- [ ] **Step 5: Commit** both repos: "/respec" (mod) and "Dungeon Skills trees" (modpack, by path).

### Task 8: In game, then release

**Test environment:**
- Add to `wltm` `build.gradle`:
  - `modRuntimeOnly` Pufferfish 0.19.2, EG 1.10.0 and dungeonskills 1.0.0, from local maven
  - mana-bar is already present
- Copy `kubejs/data/dungeonskills` into the run's `kubejs/data`.
- Clear the transformed-jar cache for EG.

- [ ] **Step 1: Run checks A–I**, each with a screenshot or chat log read back:
  - A: A new player has 2 points. `/start-dungeon` is refused with "Pick your class and subclass first: press K".
  - B: Picking Tank greys out Rogue. Picking Bulwark greys out Tank Archer and Tank Wizard. The skill screen shows only
    Permanent, Tank and Bulwark. `/start-dungeon` now works.
  - C: Killing a zombie in the dungeon adds 20 to Tank. A melee hit adds to Bulwark. A kill at the base adds nothing.
  - D: `/egtest cleared` on floor 1 gives 1 permanent point. Doing it again for the same floor gives none.
  - E: `/give-up` resets Tank and Bulwark to level 0. The permanent picks stay.
  - F: Respec:
    - with 15 emeralds it's refused with the message
    - with 16 it's done, and the trees are hidden again
    - in the dungeon it's refused
  - G: Greatsword bonus: with Big Swings, holding a greatsword raises attack damage in the F3/attribute check. Switching
    to a sword drops it.
  - H: Co-op with a second client (`ws-run.sh` client 2): the start is refused, naming the member who hasn't picked. A
    kill gives both players Tank XP. The member who died keeps their trees after respawn.
  - I: Archer: a Rogue Archer gets Archer XP from arrows. A Tank Archer uses the same Archer tree.
- [ ] **Step 2: Tune the curve** if C and D show it's far off two thirds by floor 10 (estimate from XP per floor).
  Re-run the generator and its tests.
- [ ] **Step 3: READMEs.**
  - `dungeon-skills/README.md`:
    - needs Pufferfish's Skills 0.19.2 and EG 1.10.0
    - how the trees work
    - how to edit the JSON or the generator, then `/reload`
  - A row in the modpack's main README table.
  - `release-notes/dungeon-skills-1.0.0.md`, `endless-generation-1.10.0.md` and the next `example-dungeon-1.0.14.md`.
- [ ] **Step 4: Release.**
  - Mirror the mod into `dungeon-crawler-modpack/dungeon-skills/`, with its `libs/maven` (EG 1.10.0).
  - Commit by path and push main.
  - Wait for CI to publish dungeon-skills-1.0.0, endless-generation-1.10.0 and example-dungeon-1.0.14.
  - Rebuild from a clean clone in `scratchpad/relcheck`.
- [ ] **Step 5: Download page.** Upload the zips for Dungeon Skills 1.0.0 and EG 1.10.0, edit the page from the live
  base_version, and sync the local copy.
