package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RewardClicksTest {
    private final UUID a = UUID.randomUUID();

    @Test
    void aRewardClickCountsForThatTickOnly() {
        RewardClicks c = new RewardClicks();
        c.clicked(a, 100, true);
        assertTrue(c.fresh(a, 100));    // Quick Loot takes everything in the same tick as the click
        assertFalse(c.fresh(a, 101));   // a later pickup off the floor is a normal find
    }

    @Test
    void anOtherClickClearsIt() {
        RewardClicks c = new RewardClicks();
        c.clicked(a, 100, true);
        c.clicked(a, 100, false);
        assertFalse(c.fresh(a, 100));
    }

    @Test
    void unknownPlayerIsNotFresh() {
        assertFalse(new RewardClicks().fresh(a, 0));
    }
}
