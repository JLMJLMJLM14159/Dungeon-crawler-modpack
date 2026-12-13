package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PanelSideTest {
    @Test
    void goesOnTheRightWhenThereIsRoom() {
        assertFalse(PanelSide.onLeft(300, 300, 50));   // a tie: right, out of Curios' way
        assertFalse(PanelSide.onLeft(400, 60, 50));    // right has room, even if left has more
    }

    @Test
    void goesOnTheLeftOnlyWhenTheRightIsTooSmall() {
        assertTrue(PanelSide.onLeft(300, 40, 50));
        assertFalse(PanelSide.onLeft(30, 40, 50));     // neither fits: the bigger one
    }
}
