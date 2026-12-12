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
    void onlyTemporaryItemsComeOutMarked() {
        assertTrue(Routes.markOnTakeOut(TEMP));
        assertFalse(Routes.markOnTakeOut(SAFE));
    }
}
