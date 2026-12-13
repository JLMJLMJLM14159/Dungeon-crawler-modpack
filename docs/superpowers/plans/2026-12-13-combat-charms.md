# Combat Rings and Charms Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Mana Charms 1.3.0 with 5 combat charms, 6 combat rings and 3 charm slots, plus the example dungeon's loot
tables carrying all 11.

**Architecture:** The decisions the hooks make (does this ring fire, how much to heal, is Last Stand ready) live in a
pure `CombatRules` class with JUnit tests. `CombatEvents` wires them to Forge damage events. Stat charms are attribute
modifiers through the existing `charm(...)` helper. Bolt follows the Shockwave pattern (key → `AbilityPacket` →
`Abilities.use`).

**Tech Stack:** Forge 1.20.1 (ModDevGradle legacyforge), Java 17, Curios, Mana Bar, JUnit 5; Python unittest for loot.

**Spec:** `/home/user/dungeon-crawler-modpack/docs/superpowers/specs/2026-12-13-combat-charms-design.md`

## Global Constraints

- Repo: `/home/user/mana-charms-1.20.1` (standalone) and its mirror `mana-charms/` in the modpack repo; example
  dungeon in `/home/user/dungeon-crawler-modpack/example-dungeon`.
- Version `mod_version=1.3.0`; example dungeon next patch version.
- Defaults: Strength +2 attack damage; Vitality +4 max health; Guardian +3 armour, +1 toughness; Marksman +25% arrow
  damage; Berserker +40% attack damage (MULTIPLY_BASE 0.4), −4 max health; Ember 4 s fire, 4 mana; Frost Slowness II
  (amplifier 1) 3 s, 4 mana; Vampire 15% of damage, 3 mana; Thorns 3 damage, 5 mana; Last Stand <30% health,
  Resistance II + Regeneration II 5 s, 40 mana, 30 s cooldown; Bolt key X, 6 damage, 30 mana, 3 s cooldown.
- All numbers are server config values, one config section per item, in `Config.java`'s existing style.
- Charm slot size 3 (`data/manacharms/curios/slots/charm.json`); ring slots stay 5.
- Ring damage (Thorns, Bolt) is `level.damageSources().indirectMagic(player, player)`.
- Creative players pay no mana (Mana Bar's `Mana.tryUse` already handles this; don't special-case).
- Commits authored as JLMJLMJLM14159 with the session's Co-Authored-By/Claude-Session trailer.

## Review Focus

1. Thorns triggered by its own or another ring's magic damage (two Thorns wearers hitting each other in PvP, or a mob
   hit by Bolt) — expect no loop and no Thorns from magic/thorns damage. Pinned by `thornsIgnoresMagicAndNoAttacker`.
2. Last Stand on a killing blow, and on a hit while the cooldown runs — expect nothing in both. Pinned by
   `lastStandOnlyWhenSurvivingBelowThresholdAndReady`.
3. Ember/Frost/Vampire on arrows, Shockwave or Bolt damage — expect they only fire on melee (direct entity is the
   player). Pinned by `meleeOnlyWhenDirectEntityIsAttacker`.
4. Vampire healing when the hit was fully absorbed (0 damage) — expect no heal and no mana spent. Pinned by
   `vampireHealsShareOfDamage`.
5. Bolt fired at a wall or with no mob in range — expect mana and cooldown are still spent (it was cast) but nobody is
   hurt; checked in game in Task 4.

---

### Task 1: Pure combat rules + test setup

**Files:**
- Modify: `build.gradle` (JUnit 5 like Endless Generation: `testImplementation 'org.junit.jupiter:junit-jupiter:5.10.2'`,
  `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'`, test classpath += main, `test { useJUnitPlatform() }`)
- Create: `src/main/java/com/manacharms/CombatRules.java`
- Test: `src/test/java/com/manacharms/CombatRulesTest.java`

**Interfaces:**
- Produces (all `public static`, no Minecraft types):
  - `boolean melee(boolean attackerIsPlayer, boolean directIsAttacker)`
  - `boolean thorns(boolean hasLivingAttacker, boolean attackerIsSelf, boolean magicOrThorns)`
  - `float vampireHeal(float damage, double fraction)`
  - `boolean lastStand(float healthAfter, float maxHealth, double threshold, long now, long lastUsed, int cooldownTicks)`
  - `float marksman(float damage, double bonus)`

- [ ] **Step 1: Write the failing tests**

```java
@Test void meleeOnlyWhenDirectEntityIsAttacker() {
    assertTrue(CombatRules.melee(true, true));
    assertFalse(CombatRules.melee(true, false));   // arrow
    assertFalse(CombatRules.melee(false, true));
}
@Test void thornsIgnoresMagicAndNoAttacker() {
    assertTrue(CombatRules.thorns(true, false, false));
    assertFalse(CombatRules.thorns(false, false, false));
    assertFalse(CombatRules.thorns(true, true, false));
    assertFalse(CombatRules.thorns(true, false, true));
}
@Test void vampireHealsShareOfDamage() {
    assertEquals(1.5f, CombatRules.vampireHeal(10f, 0.15), 1e-6);
    assertEquals(0f, CombatRules.vampireHeal(0f, 0.15), 1e-6);
}
@Test void lastStandOnlyWhenSurvivingBelowThresholdAndReady() {
    assertTrue(CombatRules.lastStand(5f, 20f, 0.3, 1000, 0, 600));
    assertFalse(CombatRules.lastStand(7f, 20f, 0.3, 1000, 0, 600));   // above 30%
    assertFalse(CombatRules.lastStand(0f, 20f, 0.3, 1000, 0, 600));   // dead
    assertFalse(CombatRules.lastStand(5f, 20f, 0.3, 1000, 500, 600)); // cooldown
}
@Test void marksmanAddsBonus() { assertEquals(12.5f, CombatRules.marksman(10f, 0.25), 1e-6); }
```

- [ ] **Step 2: Run** `./gradlew test` — Expected: compile failure, `CombatRules` not found.
- [ ] **Step 3: Implement `CombatRules`.** `lastStand`: `healthAfter > 0 && healthAfter < max*threshold && now-lastUsed >= cooldown`.
- [ ] **Step 4: Run** `./gradlew test` — Expected: 5 tests pass.
- [ ] **Step 5: Commit** "Combat rules and tests".

### Task 2: The five charms and 3 charm slots

**Files:** `Config.java` (sections `strength`, `vitality`, `guardian`, `marksman`, `berserker`), `ManaCharms.java`,
`data/manacharms/tags/items/charms.json`, `data/manacharms/curios/slots/charm.json` (size 3), lang, models, textures,
`CombatEvents.java` (new; registered in the `ManaCharms` constructor like `CharmEvents`).

**Interfaces:**
- Consumes: `CombatRules.marksman`.
- Produces: items `STRENGTH_CHARM`, `VITALITY_CHARM`, `GUARDIAN_CHARM`, `MARKSMAN_CHARM`, `BERSERKER_CHARM`;
  `CombatEvents` class later tasks add handlers to.

- [ ] **Step 1:** Register the four attribute charms with `charm(...)`: Strength `ATTACK_DAMAGE` ADDITION; Vitality
  `MAX_HEALTH` ADDITION; Guardian `ARMOR` + `ARMOR_TOUGHNESS` ADDITION; Berserker `ATTACK_DAMAGE` MULTIPLY_BASE +
  `MAX_HEALTH` ADDITION (negative). Tooltips show the config numbers via `CharmItem.values`.
- [ ] **Step 2:** Marksman: `LivingHurtEvent` in `CombatEvents` — if the source is an `AbstractArrow` whose owner wears
  it, `setAmount(CombatRules.marksman(...))`.
- [ ] **Step 3:** Textures: 16×16 PNGs in the existing charm style (generate with Python/PIL, palette per item).
- [ ] **Step 4:** `./gradlew build` passes. In game (test env): `/curios replace charm 0..2` with three charms works;
  `/attribute @s minecraft:generic.attack_damage get` shows +2 with Strength; max health shows 16 with Berserker.
- [ ] **Step 5: Commit** "Combat charms; 3 charm slots".

### Task 3: On-hit rings (Ember, Frost, Vampire, Thorns, Last Stand)

**Files:** `Config.java` (sections `ember`, `frost`, `vampire`, `thorns`, `laststand`), `ManaCharms.java`,
`tags/items/rings.json`, `CombatEvents.java`, lang, models, textures.

**Interfaces:**
- Consumes: `CombatRules.melee`, `thorns`, `vampireHeal`, `lastStand`; `Mana.tryUse(player, cost)`; `Charms.wears`.
- Produces: items `EMBER_RING`, `FROST_RING`, `VAMPIRE_RING`, `THORNS_RING`, `LAST_STAND_RING`; persistent-data key
  `manacharms_last_stand` (long, game time last used).

- [ ] **Step 1:** `LivingHurtEvent` (attacker side): if `melee(...)` and the player wears Ember/Frost and
  `Mana.tryUse` succeeds → `setSecondsOnFire` / Slowness. Fire and slow only, no extra damage.
- [ ] **Step 2:** `LivingDamageEvent` (after armour): Vampire heals `vampireHeal(amount, fraction)` if > 0 and mana is
  paid. Thorns on the victim side: if `thorns(...)` and mana paid, `attacker.hurt(indirectMagic(player, player), dmg)`.
  `magicOrThorns` = source is MAGIC, INDIRECT_MAGIC or THORNS.
- [ ] **Step 3:** Last Stand in `LivingDamageEvent` on the victim, using `health - amount` as `healthAfter`; on success
  apply both effects (amplifier 1, duration from config), store game time, play a sound.
- [ ] **Step 4:** `./gradlew build` + tests pass. In game: each ring checked with a zombie (fire, slowness, heal,
  zombie loses health when hitting you, effects at low health only once per 30 s); with 0 mana, the hit still lands
  with no ring effect.
- [ ] **Step 5: Commit** "On-hit combat rings".

### Task 4: Bolt Ring

**Files:** `Config.java` (`bolt`), `ManaCharms.java` (`BOLT_KEY = "key.manacharms.bolt_key"`), `Abilities.java`
(`BOLT = 3`, `bolt(player)`), `client/CharmKeys.java` (key X), lang, model, texture.

**Interfaces:** Consumes `Abilities.ready(...)`, `AbilityPacket`. Produces `Abilities.BOLT`.

- [ ] **Step 1:** `bolt(player)`: if ready and mana paid, start cooldown; raycast from the eye along the look vector up
  to `boltRange` (config, default 24) with `ProjectileUtil.getEntityHitResult`, clipped by a block raycast; hurt the
  first living hit with `indirectMagic(player, player)`; spawn `ParticleTypes.ELECTRIC_SPARK` along the line and a sound.
- [ ] **Step 2:** `./gradlew build`. In game: X with a zombie in view hurts it 6; X at a wall spends mana, hurts nobody;
  second press within 3 s does nothing.
- [ ] **Step 3: Commit** "Bolt Ring".

### Task 5: Docs, release, loot

**Files:** `README.md` (table rows, config sections, 3 charm slots), `gradle.properties` 1.3.0; example dungeon
`tools/test_loot.py` (`CHARMS` + 11 ids) and the four loot tables (armory, vault, boss, vindicator); modpack
`release-notes/mana-charms-1.3.0.md` and `release-notes/example-dungeon-<next>.md`.

- [ ] **Step 1:** Extend `CHARMS` in `test_loot.py`; run `python3 -m unittest tools/test_loot.py` — Expected: FAIL
  (new ids missing from tables).
- [ ] **Step 2:** Add the 11 entries to each table's charm pool, same weight/quality as the existing entries there.
- [ ] **Step 3:** Run the loot tests — Expected: all pass.
- [ ] **Step 4:** Build, commit, mirror, push, CI, clean-clone build, download page (per the usual release steps).
