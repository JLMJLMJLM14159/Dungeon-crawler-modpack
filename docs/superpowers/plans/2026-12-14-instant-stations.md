# Instant Stations Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A Forge 1.20.1 mod `instantstations`: furnace, blast furnace, smoker, brewing stand and campfire open a
per-player menu that processes everything at once, keeping each player's leftover fuel in that block.

**Architecture:** The cooking and brewing rules are plain Java in `com.instantstations.core` (no Minecraft types,
items as generic keys with lookup functions), tested with JUnit. A thin Minecraft layer catches the right-click,
opens a `SimpleContainer`-backed menu per player, runs the core on every slot change, and keeps fuel credit in the
block entity's Forge persistent data.

**Tech Stack:** Forge 1.20.1-47.4.29, ModDevGradle legacyforge 2.0.149, Java 17, JUnit 5.10.2.

**Spec:** `docs/superpowers/specs/2026-12-14-instant-stations-design.md`

## Global Constraints

- Mod id `instantstations`, name "Instant Stations", package `com.instantstations`, version `1.0.0`, MIT, standalone
  repo `/home/user/instant-stations-1.20.1`, mirrored to `instant-stations/` in the modpack repo. Install on server
  and client.
- Build files copied from `/home/user/base-shop-1.20.1` (minus its optional deps). No dependency on other mods.
- Fuel: burn ticks = `ForgeHooks.getBurnTime(stack, recipeType)`, halved for blasting and smoking; each item costs its
  recipe's `getCookingTime()`. Fire number = credit / 200 (furnace) or / 100 (blast furnace, smoker), rounded down.
- Brewing: blaze powder = 20 brews; outputs via `BrewingRecipeRegistry.getOutput(bottle, ingredient)`.
- Credit stored in `blockEntity.getPersistentData()` under `instantstations:credit` → compound `uuid → int`, then
  `setChanged()`.
- Temporary rule: output gets boolean tag `deeppockets_temporary` = true when its input had it.
- Menu stays valid within 8 blocks while the block is still the same kind; on close all slots go back via
  `clearContainer` (inventory, else dropped).
- Commits: author `JLMJLMJLM14159 <JLMJLMJLM14159@users.noreply.github.com>`, message ending with the session's
  Co-Authored-By / Claude-Session lines.

## Review Focus

1. Output full, or fuel runs out halfway through a stack: the rest of that stack stays in its input slot, the count
   exactly right, no item lost or duplicated. → Task 1 `stopsWhenFuelRunsOut`, `stopsWhenOutputFull`.
2. Two players with the furnace open at once: each sees only their own slots and credit; one closing doesn't touch
   the other's. → Task 2, checked in game with two clients' worth of state (credit map test in Task 1).
3. The block is broken or a dungeon floor removed while the menu is open: the player gets every item back. → Task 2
   `stillValid` + `removed` path, checked in game by breaking the furnace with items inside.
4. Fuel with a leftover (lava bucket): the empty bucket comes back, never lost. → Task 1 `fuelRemainderReturned`.
5. Shift-click of an item that is both fuel and smeltable (logs): goes to input, like vanilla. → Task 2, in game.

---

### Task 1: Scaffold and the cooking / brewing core

**Files:**
- Create: repo from base-shop's build files; `src/main/java/com/instantstations/InstantStations.java` (mod class, empty)
- Create: `src/main/java/com/instantstations/core/Cook.java`, `core/Brew.java`
- Test: `src/test/java/com/instantstations/core/CookTest.java`, `core/BrewTest.java`

**Interfaces:**
- Produces: `Cook.Result<K> Cook.run(List<Stack<K>> inputs, Stack<K> fuel, int credit, Function<K, Recipe<K>> recipe,
  ToIntFunction<K> burnTicks, Function<K, K> fuelRemainder, int outputSlots, ToIntFunction<K> maxStack)` where
  `record Stack<K>(K item, int count, boolean temp)`, `record Recipe<K>(K result, int count, int cookTicks, float xp)`,
  `record Result<K>(List<Stack<K>> inputs, Stack<K> fuel, int credit, List<Stack<K>> outputs, List<Stack<K>> fuelLeftovers, float xp)`.
  Outputs merge with the existing output slots (passed in as the first `outputSlots`... see step 3).
- Produces: `Brew.Result<K> Brew.run(List<Stack<K>> bottles, Stack<K> ingredient, Stack<K> fuel, int brews,
  BiFunction<K, K, K> output, K blazePowder)` → bottles, ingredient, fuel, brews left.

- [ ] **Step 1: Write the failing tests** (`CookTest`):
  - `coalCoversEight`: 10 iron ore (cook 200), 1 coal (1600) → 8 ingots, 2 ore left, credit 0, fuel empty.
  - `leftoverCreditKept`: 3 ore, 1 coal → 3 ingots, credit 1000.
  - `burnsFuelOnlyWhenNeeded`: credit 400, 2 ore, 5 coal → coal still 5, credit 0.
  - `stopsWhenFuelRunsOut`: 5 ore, no fuel, credit 600 → 3 ingots, 2 ore left.
  - `stopsWhenOutputFull`: 9 output slots already full of other items → nothing cooked, inputs unchanged.
  - `noRecipeStays`: a stick in the input stays.
  - `fuelRemainderReturned`: lava bucket fuel → empty bucket in `fuelLeftovers`.
  - `tempInputGivesTempOutput`: temp ore → temp ingots, kept in a separate stack from plain ingots.
  - `xpAdds`: 3 ore at 0.7 → 2.1.
  `BrewTest`: `oneBrewPerIngredient` (3 water + 1 wart + 1 blaze → 3 awkward, wart 0, brews 19),
  `noChangeNoFuelUsed`, `noFuelNoBrew`.
- [ ] **Step 2: Run** `./gradlew test` — Expected: FAIL (classes missing).
- [ ] **Step 3: Implement** `Cook.run` and `Brew.run`. Cook takes the current output slots as a list
  `List<Stack<K>> outputs` (size 9, nulls for empty) and fills them: merge into a matching stack (same item, same
  temp flag) below max size, else the first empty slot. Items are cooked one at a time per input slot, in slot
  order, so a partial stop leaves the exact remainder.
- [ ] **Step 4: Run** `./gradlew test` — Expected: PASS.
- [ ] **Step 5: Commit** "Scaffold and the cooking and brewing rules".

### Task 2: Furnace, blast furnace and smoker menus

**Files:**
- Create: `Credits.java` (read/write credit in block entity persistent data; `anyCredit(be)`),
  `StationKind.java` (enum FURNACE/BLAST/SMOKER/BREWING/CAMPFIRE: recipe type, standard ticks, burn divisor),
  `CookMenu.java`, `client/CookScreen.java`, `Clicks.java` (RightClickBlock handler), `Menus.java` (registry).
- Modify: `InstantStations.java`, lang file.

**Interfaces:**
- Consumes: `Cook.run` from Task 1.
- Produces: `Credits.get(BlockEntity, UUID) / set(...)`, `StationKind.of(BlockState)`, menu data slot 0 = fire number.

- [ ] **Step 1: Write the failing test** `CreditsTest` with a `CompoundTag`: set 1000 for player A, 0 for B →
  A reads 1000, B reads 0 and B's key is removed; `any` true until A goes to 0.
- [ ] **Step 2: Run** — Expected: FAIL. **Step 3:** implement `Credits` (pure over `CompoundTag`).
  **Step 4:** PASS.
- [ ] **Step 5: Implement the menu**: 9 input, 1 fuel, 9 output (take-only), player inventory; `slotsChanged` runs
  `Cook.run` server-side with this player's credit, writes back slots, credit, awards XP
  (`ExperienceOrb.award`), sets the block's `LIT` property to `Credits.any`. `quickMoveStack`: inventory →
  input if it has a recipe, else fuel if it burns; input/fuel/output → inventory. `removed` → `clearContainer`.
  On open, give the player anything in the vanilla block entity's slots and clear them.
  Right-click handler: cancel and `NetworkHooks.openScreen` for furnace / blast furnace / smoker (not when
  sneaking with an item in hand, so blocks can still be placed against it).
- [ ] **Step 6: Screen**: furnace texture background extended to 3x3 / 3x3, flame sprite with the number beside it.
- [ ] **Step 7: In game** (test pack): smelt 10 raw iron with 1 coal → 8 ingots, 2 raw iron, fire shows 0; 3 more
  with a second coal; close and reopen, fire still 5 for this player; second test player (`/execute as` is not
  enough: use the dev client's second account if available, else check `Credits` per UUID in the NBT with
  `/data get block`). Break the furnace with items in the menu → items returned. Screenshots.
- [ ] **Step 8: Commit** "Furnace, blast furnace and smoker: instant, per player".

### Task 3: Brewing stand and campfire

**Files:** Create `BrewMenu.java`, `client/BrewScreen.java`; extend `CookMenu` for the campfire (no fuel slot,
`StationKind.CAMPFIRE`); `Clicks` handles both.

- [ ] **Step 1:** Brewing menu: 3 bottles, ingredient, fuel (blaze powder only); runs `Brew.run` on change; credit
  in brews.
- [ ] **Step 2:** Campfire: only lit (`CampfireBlock.LIT`), and not when the held item is flint and steel, fire
  charge, a shovel, a water bucket or a potion (vanilla handles those). Vanilla campfire items on it: give them to
  the opener.
- [ ] **Step 3: In game**: brew awkward potions; cook beef on a lit campfire. Screenshots.
- [ ] **Step 4: Commit** "Brewing stand and campfire".

### Task 4: Docs and release

- [ ] README (what each station does, Temporary rule, no hoppers), release note `instant-stations-1.0.0.md`, modpack
  README row, mirror into `instant-stations/`, push, check CI, add a card to the download page, screenshots to the
  user.
