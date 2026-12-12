package com.dungeonskills.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResetsTest {
    @Test
    void allLeaveReasonsReset() {
        for (String r : new String[]{"GAVE_UP", "KICKED", "LEFT_PARTY", "LEFT_DUNGEON", "RUN_OVER"})
            assertTrue(Resets.resetsOn(r), r);
        assertFalse(Resets.resetsOn("DIED"));
    }

    @Test
    void staleTreesClearedOnlyOutsideEveryRun() {
        assertTrue(Resets.clearAtBase(false));
        assertFalse(Resets.clearAtBase(true)); // a dead co-op member is still in the run: keep their trees
    }
}
