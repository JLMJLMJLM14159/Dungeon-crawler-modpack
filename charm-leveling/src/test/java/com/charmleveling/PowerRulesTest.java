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
    void overridesAreReadFromIdEqualsShare() {
        Map<String, Double> m = PowerRules.overrides(List.of("manacharms:dash_ring=0.01", " manacharms:leap_ring = 0.015 ",
                "broken", "manacharms:bolt_ring=abc", "=0.3"));
        assertEquals(Map.of("manacharms:dash_ring", 0.01, "manacharms:leap_ring", 0.015), m);
    }

    @Test
    void shareForAnItemFallsBackToTheDefault() {
        Map<String, Double> m = Map.of("manacharms:dash_ring", 0.01);
        assertEquals(0.01, PowerRules.share(m, "manacharms:dash_ring", 0.02), 1e-9);
        assertEquals(0.02, PowerRules.share(m, "manacharms:bolt_ring", 0.02), 1e-9);
    }
}
