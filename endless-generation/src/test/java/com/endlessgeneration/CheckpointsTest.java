package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckpointsTest {
    @Test
    void onlyDeeperThanTheCheckpointCounts() {
        assertFalse(Checkpoints.canSet(1, 1));   // floor 1 is where everyone starts anyway
        assertTrue(Checkpoints.canSet(2, 1));
        assertFalse(Checkpoints.canSet(3, 3));
        assertFalse(Checkpoints.canSet(2, 5));
        assertTrue(Checkpoints.canSet(6, 5));
    }

    @Test
    void runsStartOnTheCheckpointFloor() {
        assertEquals(1, Checkpoints.startFloor(0));  // no checkpoint saved yet
        assertEquals(1, Checkpoints.startFloor(1));
        assertEquals(4, Checkpoints.startFloor(4));
    }

    @Test
    void oldPerPlayerCheckpointsBecomeTheDeepestOne() {
        assertEquals(0, Checkpoints.fromOldPerPlayer(java.util.List.of()));
        assertEquals(5, Checkpoints.fromOldPerPlayer(java.util.List.of(3, 5, 2)));
    }
}
