package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PendingPromotionsTest {
    private final UUID a = UUID.randomUUID();

    @Test void takeIsTrueOnce() {
        PendingPromotions p = new PendingPromotions();
        p.add(a);
        assertTrue(p.take(a));
        assertFalse(p.take(a));
    }

    @Test void unknownIsFalse() { assertFalse(new PendingPromotions().take(a)); }

    @Test void saveLoadRoundTrip() {
        PendingPromotions p = new PendingPromotions();
        p.add(a);
        List<String> saved = p.save();
        PendingPromotions q = new PendingPromotions();
        q.load(saved);
        assertTrue(q.take(a));
        assertFalse(q.take(UUID.randomUUID()));
    }
}
