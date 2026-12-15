package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SpectateRulesTest {
    final UUID a = new UUID(0, 1), b = new UUID(0, 2), c = new UUID(0, 3);

    @Test void keepsWatchingTheSameTeammateWhileTheyPlay() {
        assertEquals(b, SpectateRules.target(List.of(a, b, c), b, false));
    }

    @Test void switchingGoesToTheNextTeammateAndWrapsAround() {
        assertEquals(c, SpectateRules.target(List.of(a, b, c), b, true));
        assertEquals(a, SpectateRules.target(List.of(a, b, c), c, true));
    }

    @Test void aTeammateWhoStopsPlayingIsReplacedByTheFirstStillPlaying() {
        assertEquals(a, SpectateRules.target(List.of(a, c), b, false));
        assertEquals(a, SpectateRules.target(List.of(a, c), null, false));
    }

    @Test void nobodyLeftToWatch() {
        assertNull(SpectateRules.target(List.of(), a, true));
    }

    @Test void switchingWithOneTeammateStaysOnThem() {
        assertEquals(a, SpectateRules.target(List.of(a), a, true));
    }
}
