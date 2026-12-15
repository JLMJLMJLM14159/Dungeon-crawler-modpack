# Modular Rings and Charms Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rings (band + stone) and charms (necklace + stone) become Truly Modular items whose stone picks the effect and whose band scales it, still worn in Curios, one of each effect, and levelled by Charm Leveling.

**Architecture:** Mana Charms 2.0.0 registers two modular items (`manacharms:ring`, `manacharms:charm`) that implement Modular Item API's `ModularItem` and Curios' `ICurioItem`. An `Effect` enum replaces the 19 per-item registry objects in every effect check; a stack's effect comes from its stone module's material, its band bonus from its root module's material. Old items stay registered and convert themselves on tick. Charm Leveling and the example dungeon follow.

**Tech Stack:** Forge 1.20.1-47.4.29, ModDevGradle legacyforge, Java 17, JUnit 5, Mojmap; Modular Item API 1.1.49 (`maven.modrinth:modular-item-api:1.1.49-1.20.1-neoforge`, with `architectury-api:9.2.14+forge`), Curios.

**Spec:** `docs/superpowers/specs/2026-12-15-modular-rings-design.md`

## Global Constraints

- Mana Charms 2.0.0 needs Modular Item API 1.1.49+ (mandatory dependency in mods.toml). Charm Leveling 1.1.0 needs Mana Charms 2.0.0+.
- Band/necklace bonus defaults: copper +0%, iron +10%, gold +20%, diamond +35%, netherite +50% (config `bandBonus`).
- Stone defaults exactly as the spec's two tables (config `stones`, entries `effect=item_id`).
- Power = (1 + band bonus) × Charm Leveling power. Mana costs, cooldowns, Glass and Berserker downsides never scale.
- Only one of each effect worn, whatever the band.
- Old item ids stay registered, hidden from creative, no recipes; they convert to modular with an iron band, keeping NBT (Weapon Leveling level/XP).
- Loot band weights: copper 40, iron 40, gold 15, diamond 4, netherite 1.
- No new world needed. Commits as `JLMJLMJLM14159`, messages end with the session's Co-Authored-By / Claude-Session lines.
- After gameplay changes, in-game screenshots to the user (CLAUDE.md).

## Review Focus

1. A ring with no stone (built at the workbench and never finished) must equip harmlessly: no effect, no crash, tooltip says "No stone". Test in Task 3.
2. Two rings with the same stone but different bands: the second must be refused in every equip path (Curios screen, right-click, shift-click). Test in Task 4.
3. A stone material removed from config (or a config typo) must not crash on load or tooltip; that ring just has no effect. Test in Task 1.
4. Old item in a Curios slot at login (not just in the inventory) must convert and keep working. Test in Task 5.
5. Charm Leveling's old config entries (`manacharms:dash_ring=0.01`) must still apply to Dash. Test in Task 7.

---

### Task 1: Effect enum and pure rules (Mana Charms)

**Files:**
- Create: `mana-charms-1.20.1/src/main/java/com/manacharms/Effect.java`
- Create: `mana-charms-1.20.1/src/main/java/com/manacharms/ModularRules.java`
- Test: `mana-charms-1.20.1/src/test/java/com/manacharms/ModularRulesTest.java`

**Interfaces:**
- Produces: `enum Effect { DASH, SHOCKWAVE, SEEKER, BLOODTHIRST, MENDING, EMBER, FROST, VAMPIRE, THORNS, LAST_STAND, BOLT, MANA_CRYSTAL, FLOWING, GLASS, STRENGTH, VITALITY, GUARDIAN, MARKSMAN, BERSERKER }` with `String id()` (lower-case name, e.g. `last_stand`), `boolean ring()`, `String legacyItem()` (e.g. `manacharms:dash_ring`, `manacharms:mana_crystal`), `String defaultStone()` (item id from the spec tables), `static Effect byId(String)` (null if unknown), `static Effect byLegacyItem(String)` (null if unknown).
- Produces: `ModularRules.parseStones(List<String> entries) -> Map<String, Effect>` (stone item id → effect; bad entries skipped), `ModularRules.parseBands(List<String> entries) -> Map<String, Double>` (material key → bonus), `ModularRules.effectFor(Map<String, Effect> stones, @Nullable String stoneItem, boolean ring) -> @Nullable Effect` (null when missing, unknown, or a charm stone in a ring), `ModularRules.bandBonus(Map<String, Double> bands, @Nullable String material) -> double` (0 if unknown), `ModularRules.canWear(Collection<Effect> wornElsewhere, @Nullable Effect effect) -> boolean`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void everyEffectHasItsSpecStone() {
    assertEquals("minecraft:feather", Effect.DASH.defaultStone());
    assertEquals("minecraft:nether_star", Effect.LAST_STAND.defaultStone());
    assertEquals("minecraft:netherite_scrap", Effect.BERSERKER.defaultStone());
    assertEquals(19, Effect.values().length);
    assertEquals(11, Arrays.stream(Effect.values()).filter(Effect::ring).count());
    assertEquals(19, Arrays.stream(Effect.values()).map(Effect::defaultStone).distinct().count());
}
@Test void legacyItemsMapToEffects() {
    assertEquals(Effect.DASH, Effect.byLegacyItem("manacharms:dash_ring"));
    assertEquals(Effect.MANA_CRYSTAL, Effect.byLegacyItem("manacharms:mana_crystal"));
    assertNull(Effect.byLegacyItem("manacharms:leap_ring"));
}
@Test void stonesParseAndSkipBadEntries() {
    Map<String, Effect> s = ModularRules.parseStones(List.of("dash=minecraft:feather", "nonsense", "bolt = minecraft:blaze_rod", "nope=minecraft:dirt"));
    assertEquals(Map.of("minecraft:feather", Effect.DASH, "minecraft:blaze_rod", Effect.BOLT), s);
}
@Test void effectNeedsAKnownStoneOfTheRightKind() {
    Map<String, Effect> s = Map.of("minecraft:feather", Effect.DASH, "minecraft:bone", Effect.STRENGTH);
    assertEquals(Effect.DASH, ModularRules.effectFor(s, "minecraft:feather", true));
    assertNull(ModularRules.effectFor(s, "minecraft:bone", true));   // charm stone in a ring
    assertNull(ModularRules.effectFor(s, null, true));               // no stone yet
    assertNull(ModularRules.effectFor(s, "minecraft:dirt", true));   // removed from config
}
@Test void bandBonusDefaultsAndUnknown() {
    Map<String, Double> b = ModularRules.parseBands(List.of("copper=0", "iron=0.10", "gold=0.20", "diamond=0.35", "netherite=0.50"));
    assertEquals(0.35, ModularRules.bandBonus(b, "diamond"), 1e-9);
    assertEquals(0.0, ModularRules.bandBonus(b, "wood"), 1e-9);
    assertEquals(0.0, ModularRules.bandBonus(b, null), 1e-9);
}
@Test void oneOfEachEffect() {
    assertFalse(ModularRules.canWear(List.of(Effect.DASH), Effect.DASH));
    assertTrue(ModularRules.canWear(List.of(Effect.DASH), Effect.BOLT));
    assertTrue(ModularRules.canWear(List.of(Effect.DASH), null));     // stoneless ring is harmless
}
```

- [ ] **Step 2: Run** `./gradlew test --tests com.manacharms.ModularRulesTest` — Expected: compile FAIL (classes missing).
- [ ] **Step 3: Implement `Effect` and `ModularRules`** in the files above.
- [ ] **Step 4: Run** the same command — Expected: PASS; then `./gradlew test` all green.
- [ ] **Step 5: Commit** "Effect enum and modular rules".

### Task 2: Modular ring and charm items, parts and materials

**Files:**
- Modify: `mana-charms-1.20.1/build.gradle` (modImplementation modular-item-api and architectury, as in `personal-workbench-1.20.1/build.gradle` lines 47–49 but implementation, not compileOnly), `src/main/resources/META-INF/mods.toml` (mandatory `miapi` dependency, version 2.0.0 in `gradle.properties`)
- Create: `src/main/java/com/manacharms/ModularCharmItem.java` (extends `Item`, implements `PlatformModularItemMethods`, `ModularItem`, `ICurioItem`; stack size 1)
- Modify: `ManaCharms.java` (register `ring` and `charm`; also add them to Modular Item API's `RegistryInventory.modularItems`)
- Create data: `data/miapi/modules/manacharms/ring_band.json` (`itemId` `manacharms:ring`, materials `metal` + diamond, slot 0 allows `manacharms_ring_stone`), `ring_stone.json`, `charm_necklace.json` (`itemId` `manacharms:charm`), `charm_stone.json`; `data/miapi/create_options/manacharms_ring.json`, `manacharms_charm.json`; one material per stone in `data/miapi/materials/manacharms/<effect>.json` (group `manacharms_ring_stone` or `manacharms_charm_stone`, `items` = the stone item, a `color`); `data/curios/tags/items/ring.json` and `charm.json` add the two items.
- Create assets: band, necklace and stone models/textures under `assets/miapi/models/item/manacharms/...`, greyscale so the material palette tints them; lang names "Ring", "Charm", "Band", "Necklace", "Stone".

**Interfaces:**
- Produces: `ManaCharms.RING`, `ManaCharms.CHARM` (`RegistryObject<Item>`); module names `manacharms_ring_band`, `manacharms_ring_stone`, `manacharms_charm_necklace`, `manacharms_charm_stone`.

- [ ] **Step 1: Build** `./gradlew build` — Expected: BUILD SUCCESSFUL.
- [ ] **Step 2: In-game check (test client):** the Modular Workbench's new-item list shows Ring and Charm; build an iron-band ring with a feather stone and a gold necklace with a bone stone. Expected: both craft, show tinted band/stone in the inventory, and go in Curios ring/charm slots. No "Exception during reload" mentioning manacharms in the log.
- [ ] **Step 3: Commit** "Modular ring and charm items".

### Task 3: Reading and making modular stacks

**Files:**
- Create: `src/main/java/com/manacharms/ModularCharms.java`
- Modify: `Config.java` (`stones` list, defaults from `Effect.defaultStone()`; `bandBonus` list, defaults from Global Constraints)
- Create: `src/main/java/com/manacharms/CharmCommand.java` (`/manacharms give <player> <effect> [band]`, op level 2)

**Interfaces:**
- Consumes: Task 1 rules; Task 2 items/modules.
- Produces: `ModularCharms.effect(ItemStack) -> @Nullable Effect` (reads the stone module's material, maps its first `items` entry through `ModularRules.effectFor`; also returns the effect for an old legacy item), `ModularCharms.bandBonus(ItemStack) -> double`, `ModularCharms.make(Effect, String bandMaterial) -> ItemStack` (builds the `ModuleInstance` tree with `MaterialProperty.setMaterial` and `writeToItem`).

- [ ] **Step 1: In-game RED:** `/manacharms give @s bolt gold` — Expected: unknown command.
- [ ] **Step 2: Implement** the class, config and command.
- [ ] **Step 3: In-game GREEN:** `/manacharms give @s bolt gold` gives a ring whose tooltip says "Bolt Ring", "Gold band", "Power +20%"; a ring built at the workbench with only a band says "No stone" and equips without error (Review Focus 1). Screenshot both tooltips.
- [ ] **Step 4: Commit** "Read and make modular rings; give command".

### Task 4: Effects run on `Effect`; one of each; power; tooltip

**Files:**
- Modify: `Charms.java` (`wears(LivingEntity, Effect)`, `worn(LivingEntity, Effect) -> ItemStack`, `power(LivingEntity, Effect)`, `power(ItemStack, @Nullable LivingEntity)` = (1 + `ModularCharms.bandBonus`) × `CharmPowerEvent` power, `used(ServerPlayer, Effect)`), every caller in `Dash.java`, `CharmEvents.java`, `CombatEvents.java`, `Abilities.java`, `client/CharmKeys.java` (all 29 `Charms.*` calls).
- Modify: `ModularCharmItem` (`canEquip` via `ModularRules.canWear` over the other Curios slots; attribute modifiers for passive charms from the effect's existing `Modifiers`; tooltip lines: effect description with its existing lang key, band, power, mana cost; display name "<Effect> Ring/Charm").
- Move each effect's tooltip args, cost and attribute modifiers from the `ManaCharms` registrations into `Effect`-keyed lookups so old items and modular items share them.

**Interfaces:**
- Consumes: Task 3 `ModularCharms.effect`, `bandBonus`.
- Produces: `Charms.wears/worn/power/used` with `Effect` (Charm Leveling and add-ons use `worn` and `CharmUsedEvent` unchanged).

- [ ] **Step 1: Unit test** in `CombatRulesTest` or a new `PowerTest`: `Charms.combine(1.20, 1.10)` (band bonus 0.20 × level power 1.10) returns 1.32 — run, FAIL, implement `static double combine(double bandBonus, double levelPower)` returning `(1 + bandBonus) * Math.max(1, levelPower)`, PASS.
- [ ] **Step 2: Rewrite the call sites; build** — Expected: BUILD SUCCESSFUL, all tests green.
- [ ] **Step 3: In-game:** wear an iron-band Dash Ring: C dashes. Try equipping a second Dash Ring with a gold band through the Curios screen, right-click and shift-click — Expected: refused each time (Review Focus 2). Wear a Strength Charm with a netherite necklace: attack damage rises by 2 × 1.5 = 3. Screenshot.
- [ ] **Step 4: Commit** "Effects keyed by Effect; one of each; band power".

### Task 5: Old items convert

**Files:**
- Modify: `CharmItem.java` (`inventoryTick` and `ICurioItem.curioTick`: on the server, replace the stack in place with `ModularCharms.make(effect, "iron")`, copying the old stack's NBT tag into the new one; hide from creative tab)
- Remove old recipes, if any, and old items from the creative tab.

- [ ] **Step 1: In-game RED (before the change, with Task 4 built):** `/give @s manacharms:dash_ring` stays an old Dash Ring.
- [ ] **Step 2: Implement.**
- [ ] **Step 3: In-game GREEN:** the given old ring becomes "Dash Ring, Iron band" within a second; an old ring put in a Curios slot with `/curios replace` before logging out converts on login and dashes (Review Focus 4); a ring at Weapon Leveling level 5 keeps level 5.
- [ ] **Step 4: Commit** "Old rings and charms turn into modular ones".

### Task 6: Loot function

**Files:**
- Create: `src/main/java/com/manacharms/SetCharmFunction.java` (loot item function `manacharms:set_charm`, JSON `{"effects": ["dash", ...] | "random_ring" | "random_charm", "bands": {"copper": 40, ...}}`, defaults from Global Constraints; turns the entry's item into `ModularCharms.make`)
- Create: `src/main/java/com/manacharms/BandPicker.java`; Test: `src/test/java/com/manacharms/BandPickerTest.java`

**Interfaces:**
- Produces: `BandPicker.pick(Map<String, Integer> weights, int roll) -> String` with `roll` in `[0, total)`; loot function id `manacharms:set_charm`.

- [ ] **Step 1: Test:** weights copper 40, iron 40, gold 15, diamond 4, netherite 1 — `pick(w, 0)` = copper, `pick(w, 40)` = iron, `pick(w, 95)` = diamond, `pick(w, 99)` = netherite. Run, FAIL, implement (iterate in insertion order, `LinkedHashMap`), PASS.
- [ ] **Step 2: In-game:** a test loot table `{"type":"chest","pools":[{"rolls":200,"entries":[{"type":"item","name":"manacharms:ring","functions":[{"function":"manacharms:set_charm","effects":"random_ring"}]}]}]}` rolled into a chest gives 200 rings, all 11 ring effects present, bands roughly 40/40/15/4/1.
- [ ] **Step 3: Commit** "set_charm loot function".

### Task 7: Charm Leveling 1.1.0

**Files:**
- Modify: `charm-leveling-1.20.1/src/main/java/com/charmleveling/CharmLeveling.java` (power and XP keyed by `ModularCharms.effect(stack).id()`), `Config.java` (default `List.of("dash=0.01")`), `PowerRules.java` (an entry whose key is an old item id maps through `Effect.byLegacyItem`)
- Replace `data/.../levelable_items/*.json` with `ring.json` and `charm.json`; tag `charmleveling:levelable` = `manacharms:ring`, `manacharms:charm`.
- Test: `PowerRulesTest.java`

- [ ] **Step 1: Tests:** `PowerRules.overrides(List.of("dash=0.01"))` = `{dash: 0.01}`; `PowerRules.overrides(List.of("manacharms:dash_ring=0.01"))` = `{dash: 0.01}` (Review Focus 5); `share(map, "dash", 0.02)` = 0.01, `share(map, "bolt", 0.02)` = 0.02. Run, FAIL, implement, PASS.
- [ ] **Step 2: In-game:** kill mobs wearing a modular Bolt Ring; it gains XP and a level-up toast; tooltip power rises with the band bonus (gold band level 10: (1.20) × (1 + 10 × 0.02) = 1.44 → "Power +44%").
- [ ] **Step 3: Commit** "Charm Leveling 1.1.0 for modular rings".

### Task 8: Example dungeon and Base Shop

**Files:**
- Modify every `manacharms:*_ring` / charm entry in `dungeon-crawler-modpack/example-dungeon/kubejs/data/**/loot_tables/**` to `manacharms:ring` / `manacharms:charm` + `manacharms:set_charm` with the same effect (keep weights and conditions); the boss/vault "any charm" pools use `random_ring` / `random_charm`.
- Add amethyst shards and glass to library and supply chests; make quartz, redstone and lapis a little more common in ore/supply chests.
- `dungeonskills/puffish_skills/categories/permanent/definitions.json`: the three `give_item` rewards become `manacharms:ring` with `miapi_modules` for an iron band and the feather (Dash) or gunpowder (Shockwave) stone.
- `base-shop-1.20.1/src/main/resources/baseshop/default_raw_prices.json`: drop the old ring/charm entries; add stone prices that are missing (amethyst shard, glass, magma cream, quartz, lapis) so rings can be priced from parts.
- Test: `example-dungeon/tools/test_loot.py`

- [ ] **Step 1: Tests:** no loot table names an old ring/charm id; every `manacharms:ring`/`charm` entry has a `set_charm` function; amethyst shard and glass appear in library and supplies. Run, FAIL, change the data, PASS (all tests).
- [ ] **Step 2: In-game:** `/reload` has no loot parse errors; rolling vault and boss tables gives modular rings with bands; picking Shadow gives an iron-band Dash Ring in a ring slot. Screenshot.
- [ ] **Step 3: Commit** in the monorepo (Base Shop in its own repo first).

### Task 9: Release

- [ ] Mirror Mana Charms 2.0.0, Charm Leveling 1.1.0, Base Shop (if changed) into the monorepo; README updates (Mana Charms needs Truly Modular; band and stone tables); release notes for each, each saying no new world is needed.
- [ ] Push; wait for CI; download jars; update the download page cards (blob, SHA, description) and the example dungeon card.
- [ ] Send screenshots: workbench building a ring, tooltip with band and power, refused second Dash Ring, chest loot with modular rings.
