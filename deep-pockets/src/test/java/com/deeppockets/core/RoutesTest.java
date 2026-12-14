package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import static com.deeppockets.core.Routes.Section.SAFE;
import static com.deeppockets.core.Routes.Section.TEMP;
import static org.junit.jupiter.api.Assertions.*;

class RoutesTest {
    @Test
    void pickupsInARunAreTemporary() {
        assertEquals(TEMP, Routes.pickup(true));
        assertEquals(SAFE, Routes.pickup(false));
    }

    @Test
    void puttingAwayKeepsWhatItWas() {
        assertEquals(TEMP, Routes.putAway(true, true));     // marked, in a run
        assertEquals(SAFE, Routes.putAway(true, false));    // brought in from Safe
        assertEquals(SAFE, Routes.putAway(false, true));    // a stray mark outside a run counts for nothing
    }

    @Test
    void temporaryItemsCantBeTakenOut() {
        assertTrue(Routes.canTakeOut(SAFE));
        assertFalse(Routes.canTakeOut(TEMP));
    }

    @Test
    void markedItemsCantBeHeld() {
        assertTrue(Routes.canHold(false));
        assertFalse(Routes.canHold(true));   // on the hotbar, armour, offhand or cursor: back into Temporary
    }

    @Test
    void shiftClickedOutOfAContainer() {
        assertEquals(SAFE, Routes.fromContainer(false, false, false));  // outside a run
        assertEquals(TEMP, Routes.fromContainer(true, false, false));   // a dungeon chest, furnace output...
        assertEquals(SAFE, Routes.fromContainer(true, true, false));    // a reward chest (safeLootTables)
        assertEquals(TEMP, Routes.fromContainer(true, true, true));     // a temporary item put into the reward chest
    }

    @Test
    void temporaryIsOnlyHalvedWhenTheRunIsLeft() {
        assertFalse(Routes.halveAfterDeath(true));   // a run-mate is still going: it waits, still Temporary
        assertTrue(Routes.halveAfterDeath(false));   // solo, last one down, or the run is over
    }
}
