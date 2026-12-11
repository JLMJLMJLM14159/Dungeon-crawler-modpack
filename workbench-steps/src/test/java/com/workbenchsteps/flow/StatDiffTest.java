package com.workbenchsteps.flow;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StatDiffTest {
    @Test
    void diffDirection() {
        assertEquals(-1, new StatDiff("Damage", 6, 4.8, false).direction());
        assertEquals(1, new StatDiff("Slashing Damage", 0, 5, false).direction());
        assertEquals(1, new StatDiff("Weight", 1.6, 1.2, true).direction());
        assertEquals(-1, new StatDiff("Weight", 1.2, 1.6, true).direction());
        assertEquals(0, new StatDiff("Speed", 1.6, 1.6, false).direction());
    }

    @Test
    void changedIgnoresRoundingNoise() {
        assertFalse(new StatDiff("Speed", 1.6, 1.60000001, false).changed());
        assertTrue(new StatDiff("Damage", 6, 4.8, false).changed());
    }

    @Test
    void formatTrims() {
        assertEquals("4.8", StatDiff.format(4.80));
        assertEquals("265", StatDiff.format(265.0));
        assertEquals("7.68", StatDiff.format(7.6833));
        assertEquals("-0.5", StatDiff.format(-0.5));
    }
}
