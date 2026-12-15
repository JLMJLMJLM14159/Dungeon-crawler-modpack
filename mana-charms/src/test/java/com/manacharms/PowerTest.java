package com.manacharms;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PowerTest {
    @Test
    void goldBandTimesLevelPower() {
        assertEquals(1.32, Charms.combine(0.20, 1.10), 1e-9);
    }

    @Test
    void levelPowerBelowOneCountsAsOne() {
        assertEquals(1.5, Charms.combine(0.5, 0.2), 1e-9);
    }
}
