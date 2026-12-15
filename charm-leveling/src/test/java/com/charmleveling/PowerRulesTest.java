package com.charmleveling;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PowerRulesTest {
    @Test
    void eachLevelAddsItsShare() {
        assertEquals(1.0, PowerRules.power(0, 0.02), 1e-9);
        assertEquals(1.2, PowerRules.power(10, 0.02), 1e-9);
        assertEquals(1.5, PowerRules.power(50, 0.01), 1e-9);
    }

    @Test
    void negativeLevelsOrSharesDoNothing() {
        assertEquals(1.0, PowerRules.power(-3, 0.02), 1e-9);
        assertEquals(1.0, PowerRules.power(10, -0.5), 1e-9);
    }

    @Test
    void overridesAreReadFromEffectEqualsShare() {
        Map<String, Double> m = PowerRules.overrides(List.of("dash=0.01", " leap = 0.015 ", "broken", "bolt=abc", "=0.3"));
        assertEquals(Map.of("dash", 0.01, "leap", 0.015), m);
    }

    @Test
    void oldItemIdsStillWork() {
        assertEquals(Map.of("dash", 0.01), PowerRules.overrides(List.of("manacharms:dash_ring=0.01")));
        assertEquals(Map.of("mana_crystal", 0.03), PowerRules.overrides(List.of("manacharms:mana_crystal=0.03")));
        assertEquals(Map.of("strength", 0.05), PowerRules.overrides(List.of("manacharms:strength_charm=0.05")));
        assertEquals(Map.of("last_stand", 0.04), PowerRules.overrides(List.of("manacharms:last_stand_ring=0.04")));
    }

    @Test
    void shareForAnEffectFallsBackToTheDefault() {
        Map<String, Double> m = PowerRules.overrides(List.of("dash=0.01"));
        assertEquals(0.01, PowerRules.share(m, "dash", 0.02), 1e-9);
        assertEquals(0.02, PowerRules.share(m, "bolt", 0.02), 1e-9);
    }
}
