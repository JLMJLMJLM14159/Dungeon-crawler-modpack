package com.manacharms;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombatRulesTest {
    @Test void meleeOnlyWhenDirectEntityIsAttacker() {
        assertTrue(CombatRules.melee(true, true, false));
        assertFalse(CombatRules.melee(true, false, false));   // arrow
        assertFalse(CombatRules.melee(false, true, false));
        assertFalse(CombatRules.melee(true, true, true));     // a ring's magic damage (its direct entity is the player)
    }

    @Test void thornsIgnoresMagicAndNoAttacker() {
        assertTrue(CombatRules.thorns(true, false, false));
        assertFalse(CombatRules.thorns(false, false, false));
        assertFalse(CombatRules.thorns(true, true, false));
        assertFalse(CombatRules.thorns(true, false, true));
    }

    @Test void vampireHealsShareOfDamage() {
        assertEquals(1.5f, CombatRules.vampireHeal(10f, 50f, 0.15), 1e-6);
        assertEquals(0f, CombatRules.vampireHeal(0f, 50f, 0.15), 1e-6);
    }

    @Test void vampireOnlyCountsHealthTheMobHadLeft() {
        assertEquals(0.15f, CombatRules.vampireHeal(20f, 1f, 0.15), 1e-6);
    }

    @Test void onHitRingsNeedAHitThatDoesDamage() {
        assertTrue(CombatRules.landed(0.5f));
        assertFalse(CombatRules.landed(0f));   // blocked by a shield
    }

    @Test void sweepHitsAreNotTheMainTarget() {
        assertTrue(CombatRules.mainTarget(100, 100, true));
        assertFalse(CombatRules.mainTarget(100, 100, false)); // swept this tick, another mob
        assertTrue(CombatRules.mainTarget(100, 90, false));   // no swing this tick (another mod's melee)
    }

    @Test void neverUsedIsOffCooldown() {
        assertTrue(CombatRules.offCooldown(false, 10, 0, 60));   // new world, game time 10
        assertFalse(CombatRules.offCooldown(true, 50, 0, 60));
        assertTrue(CombatRules.offCooldown(true, 60, 0, 60));
    }

    @Test void lastStandOnlyWhenSurvivingBelowThresholdAndReady() {
        assertTrue(CombatRules.lastStand(5f, 20f, 0.3, true));
        assertFalse(CombatRules.lastStand(7f, 20f, 0.3, true));   // above 30%
        assertFalse(CombatRules.lastStand(0f, 20f, 0.3, true));   // dead
        assertFalse(CombatRules.lastStand(5f, 20f, 0.3, false));  // cooldown
    }

    @Test void marksmanAddsBonus() {
        assertEquals(12.5f, CombatRules.marksman(10f, 0.25), 1e-6);
    }

    @Test void powerScalesNumbers() {
        assertEquals(6.0, CombatRules.scale(6.0, 1.0), 1e-9);
        assertEquals(7.2, CombatRules.scale(6.0, 1.2), 1e-9);
    }

    @Test void powerScalesWholeNumbersRounded() {
        assertEquals(4, CombatRules.scale(4, 1.0));
        assertEquals(5, CombatRules.scale(4, 1.2));    // 4.8
        assertEquals(60, CombatRules.scale(60, 1.004)); // too small a change to show yet
    }

    @Test void powerNeverMakesThingsWorse() {
        assertEquals(4, CombatRules.scale(4, 0.5));
        assertEquals(6.0, CombatRules.scale(6.0, 0.5), 1e-9);
    }
}
