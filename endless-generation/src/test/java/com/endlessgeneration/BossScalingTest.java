package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BossScalingTest {
    @Test void healthStartsLowAndGrows() {
        assertEquals(0.35, BossScaling.health(1, 0.35, 0.20), 1e-9);
        assertEquals(0.55, BossScaling.health(2, 0.35, 0.20), 1e-9);
        assertEquals(1.15, BossScaling.health(5, 0.35, 0.20), 1e-9);
    }

    @Test void damageStartsAtHalf() {
        assertEquals(0.5, BossScaling.damage(1, 0.5, 0.15), 1e-9);
        assertEquals(1.1, BossScaling.damage(5, 0.5, 0.15), 1e-9);
    }

    @Test void floorBelowOneCountsAsOne() {
        assertEquals(0.35, BossScaling.health(0, 0.35, 0.20), 1e-9);
    }
}
