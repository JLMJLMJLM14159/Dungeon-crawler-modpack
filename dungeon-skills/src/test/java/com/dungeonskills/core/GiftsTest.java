package com.dungeonskills.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GiftsTest {
    @Test
    void picksGiveOnce() {
        assertEquals(1, Gifts.toGive(0, 1, true));
    }

    @Test
    void joiningOrReloadingGivesNothing() {
        assertEquals(0, Gifts.toGive(0, 1, false));   // the count is filled in on join, not by a pick
    }

    @Test
    void respecGivesNothing() {
        assertEquals(0, Gifts.toGive(1, 0, true));
    }

    @Test
    void slotNames() {
        assertEquals(0, Gifts.hotbarIndex("hotbar.0"));
        assertEquals(8, Gifts.hotbarIndex("hotbar.8"));
        assertEquals(-1, Gifts.hotbarIndex("hotbar.9"));
        assertEquals(-1, Gifts.hotbarIndex("offhand"));
        assertEquals("ring", Gifts.curiosSlot("curios:ring"));
        assertNull(Gifts.curiosSlot("hotbar.1"));
    }
}
