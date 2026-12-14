package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BlockDropsTest {
    @Test void anyBlockMinedInARunDropsSafeItems() {
        assertTrue(BlockDrops.safe(true, false));
    }

    @Test void aContainersContentsAreNotMadeSafeByBreakingIt() {
        assertFalse(BlockDrops.safe(true, true));
    }

    @Test void outsideARunNothingIsMarked() {
        assertFalse(BlockDrops.safe(false, false));
    }
}
