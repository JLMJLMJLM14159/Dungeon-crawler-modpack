package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OwnedDropsTest {
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Test void unmarkedMergeWithUnmarked() { assertTrue(OwnedDrops.canMerge(null, null)); }

    @Test void markedNeverMergeWithUnmarked() {
        assertFalse(OwnedDrops.canMerge(a, null));
        assertFalse(OwnedDrops.canMerge(null, a));
    }

    @Test void sameOwnerMerges() { assertTrue(OwnedDrops.canMerge(a, UUID.fromString(a.toString()))); }

    @Test void differentOwnersNeverMerge() { assertFalse(OwnedDrops.canMerge(a, b)); }

    @Test void onlyOwnedPickupsAreSafe() {
        assertTrue(OwnedDrops.safePickup(a));
        assertFalse(OwnedDrops.safePickup(null));
    }
}
