# Party Scaling Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Scale dungeon mob/boss health, damage and optional-mob chance by party size, with an easier solo baseline.
**Architecture:** Pure `PartyScaling` (factors), `Run.difficultyPlayers()` + saved `countAsOnePlayer`, applied in `RoomMobs.tag` (health modifier, players stored on the mob), `RoomMobs.applySettings` (chance), and a `LivingHurtEvent` handler (damage).
**Tech Stack:** Forge 1.20.1, Java 17, JUnit 5 — repo `/home/user/endless-generation-1.20.1`.
**Spec:** `docs/superpowers/specs/2026-12-15-party-scaling-design.md`

## Global Constraints
- Defaults: soloHealth 0.75, soloDamage 0.75, healthPerExtraPlayer 0.35, damagePerExtraPlayer 0.10, mobChancePerExtraPlayer 0.25.
- players ≥ 1 always; `countAsOnePlayer` → 1. EG version 1.22.0. Example dungeon 1.0.37 (totem removal).

## Review Focus
1. Bosses: party health must survive `makeBoss` (which strips floor modifiers) — own modifier UUID.
2. Ranged/indirect damage (arrows, wither skulls) must scale — use the hurt event's causing entity, not the attack attribute.
3. Old saves: runs without the new keys load as not-count-as-one.
4. A mob's health is full after scaling (setHealth to max).
5. chance 1.0 mobs never change; chance never above 1.

### Task 1: PartyScaling + Run + config (TDD)
- Test `PartyScalingTest`: `health(1,.75,.35)==.75`, `health(4,.75,.35)==1.80`, `damage(2,.75,.10)==.85`, `chance(.4f,3,.25)==.6f`, `chance(.9f,4,.25)==1f`, `chance(1f,4,.25)==1f`, `health(0,..)` treated as 1; `RunTest`-style: `difficultyPlayers()` = members, 1 when `countAsOnePlayer`, survives save/load.
- Implement, config entries, version 1.22.0, README section. Commit.

### Task 2: Apply it
- `RoomMobs.tag`: store `endlessgeneration_players`, add MULTIPLY_TOTAL health modifier (factor − 1), set full health. `applySettings` takes players for the chance roll. Hurt handler for attackers with the players key. Build, in-game check solo vs 2-player health on a zombie. Commit.

### Task 3: Release
- Totem removal (done, b569657) + EG 1.22.0 release notes, mirror, merge, CI, page, screenshots.
