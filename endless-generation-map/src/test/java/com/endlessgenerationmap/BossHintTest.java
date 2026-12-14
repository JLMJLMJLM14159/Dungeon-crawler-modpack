package com.endlessgenerationmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossHintTest {
    @Test void beforeItsPlacedTheMarkerIsAtTheFloorsEdgeTowardsTheBoss() {
        // start cell (10, 20), boss to the east (+x), floor size 6: the boss room goes 6 cells east
        BossHint h = BossHint.estimate(10, 20, 1, 0, 6);
        assertFalse(h.exact());
        assertEquals(16.5, h.centreX());
        assertEquals(20.5, h.centreZ());
    }

    @Test void northIsNegativeZ() {
        BossHint h = BossHint.estimate(0, 0, 0, -1, 4);
        assertEquals(0.5, h.centreX());
        assertEquals(-3.5, h.centreZ());
    }

    @Test void oncePlacedTheMarkerIsTheMiddleOfTheRoom() {
        BossHint h = BossHint.room(30, -8, 2, 2);
        assertTrue(h.exact());
        assertEquals(31.0, h.centreX());
        assertEquals(-7.0, h.centreZ());
        assertEquals(2, h.cellsX());
    }

    @Test void encodesToTheSameHint() {
        for (BossHint h : new BossHint[]{BossHint.room(30, -8, 2, 1), BossHint.estimate(1, 2, 0, 1, 5)}) {
            net.minecraft.network.FriendlyByteBuf buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            h.encode(buf);
            assertEquals(h, BossHint.decode(buf));
        }
    }
}
