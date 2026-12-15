package com.personalworkbench;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandoverTest {
    @Test
    void openMenuOfLivingPlayerTakesQueuedChanges() {
        assertTrue(new Handover().acceptsQueuedChange(true));
    }

    @Test
    void afterTheItemWasHandedBackQueuedChangesAreDropped() {
        Handover h = new Handover();
        h.finish();
        assertFalse(h.acceptsQueuedChange(true));
    }

    @Test
    void deadPlayerTakesNoQueuedChanges() {
        assertFalse(new Handover().acceptsQueuedChange(false));
    }
}
