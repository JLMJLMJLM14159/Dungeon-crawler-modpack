package com.dungeonskills.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FloorPointsTest {
    @Test void firstClearEarns() { assertTrue(FloorPoints.earns(0, 1)); }

    @Test
    void waystoneSkipEarnsOnce() {
        assertTrue(FloorPoints.earns(3, 5));
        assertFalse(FloorPoints.earns(5, 2));
    }

    @Test void repeatFloorNoPoint() { assertFalse(FloorPoints.earns(4, 4)); }
}
