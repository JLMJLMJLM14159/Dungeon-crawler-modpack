package com.brokenweaponicons;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrokenStacksTest {
    @Test
    void onlyBrokenItemsHoldingSomethingAreUnwrapped() {
        assertTrue(BrokenStacks.shouldUnwrap("weaponleveling:broken", true));
        assertFalse(BrokenStacks.shouldUnwrap("weaponleveling:broken", false));
        assertFalse(BrokenStacks.shouldUnwrap("minecraft:iron_sword", true));
        assertFalse(BrokenStacks.shouldUnwrap(null, true));
    }
}
