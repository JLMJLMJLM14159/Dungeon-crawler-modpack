package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DownRulesTest {
    @Test
    void goesDownOnlyWithATeammateStillUp() {
        assertTrue(DownRules.goesDown(true, false, false, 1, 30));
        assertFalse(DownRules.goesDown(true, false, false, 0, 30));   // solo or last one up: dies as before
    }

    @Test
    void neverDownsOutsideARunOrTwice() {
        assertFalse(DownRules.goesDown(false, false, false, 2, 30));  // not in a run
        assertFalse(DownRules.goesDown(true, true, false, 2, 30));    // the void or /kill
        assertFalse(DownRules.goesDown(true, false, true, 2, 30));    // already down: bleeding out
    }

    @Test
    void zeroSecondsTurnsItOff() {
        assertFalse(DownRules.goesDown(true, false, false, 3, 0));
    }

    @Test
    void secondsLeftCountDownAndBleedOut() {
        assertEquals(30, DownRules.secondsLeft(100, 100, 30));
        assertEquals(29, DownRules.secondsLeft(100, 120, 30));
        assertEquals(1, DownRules.secondsLeft(100, 100 + 599, 30));   // rounds up: never shows 0 while still down
        assertFalse(DownRules.bledOut(100, 100 + 599, 30));
        assertTrue(DownRules.bledOut(100, 100 + 600, 30));
    }

    @Test
    void onlyAnUpRunMateCanRevive() {
        assertTrue(DownRules.canRevive(true, true, false));
        assertFalse(DownRules.canRevive(false, true, false));   // the one clicked isn't down
        assertFalse(DownRules.canRevive(true, false, false));   // not in the same run
        assertFalse(DownRules.canRevive(true, true, true));     // the one clicking is down too
    }
}
