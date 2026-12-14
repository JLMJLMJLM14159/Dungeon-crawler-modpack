package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossPadTest {
    // Doorways are the middle 4 blocks of a 16-block wall (6..9 in the cell); the door's marker is on 7, or on 8 when
    // the room is turned. The 2x2 pad covers the middle two (7 and 8) and the two floor rows in front of the doorway.

    @Test void eastFacingDoorMarkerOn7() {
        assertArrayEquals(new int[] {98, 39}, BossPad.corner(100, 39, 1, 0));
    }

    @Test void northFacingDoorMarkerOn7() {
        assertArrayEquals(new int[] {55, 201}, BossPad.corner(55, 200, 0, -1));
    }

    @Test void southFacingDoorMarkerOn8() {
        assertArrayEquals(new int[] {55, 8}, BossPad.corner(56, 10, 0, 1));
    }

    @Test void negativeCoordinates() {
        // -9 is block 7 of its cell
        assertArrayEquals(new int[] {-39, -9}, BossPad.corner(-40, -9, -1, 0));
    }

    @Test void standingOnThePad() {
        int[] c = {98, 39};
        assertTrue(BossPad.on(98, 39, c));
        assertTrue(BossPad.on(99, 40, c));
        assertFalse(BossPad.on(97, 39, c));
        assertFalse(BossPad.on(98, 41, c));
    }

    // The way down: a 2x2 on the two middle blocks of an even-width room (a 16-wide room has no single middle block).

    @Test void exitPadIsTheMiddleTwoOfA16WideRoom() {
        assertArrayEquals(new int[] {7, 23}, BossPad.middle(0, 15, 16, 31));
    }

    @Test void exitPadIsTheMiddleTwoOfA32WideRoom() {
        assertArrayEquals(new int[] {15, 15}, BossPad.middle(0, 31, 0, 31));
    }

    @Test void exitPadIsTheMiddleTwoAtNegativeCoordinates() {
        assertArrayEquals(new int[] {-9, -25}, BossPad.middle(-16, -1, -32, -17));
    }
}
