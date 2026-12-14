package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PerPlayerTest {
    private static final UUID A = new UUID(1, 2), B = new UUID(3, 4);

    @Test void eachPlayerGetsTheirOwnCopy() {
        PerPlayer<List<String>> loot = new PerPlayer<>();
        loot.get(A, ArrayList::new).add("diamond");
        assertEquals(List.of("diamond"), loot.get(A, ArrayList::new));
        assertEquals(List.of(), loot.get(B, ArrayList::new));
    }

    @Test void aCopyIsOnlyMadeOnce() {
        PerPlayer<List<String>> loot = new PerPlayer<>();
        int[] made = {0};
        for (int i = 0; i < 3; i++) loot.get(A, () -> { made[0]++; return new ArrayList<>(); });
        assertEquals(1, made[0]);
        assertTrue(loot.has(A));
        assertFalse(loot.has(B));
    }

    @Test void seedsDifferByPlayerButStayTheSameForOnePlayer() {
        assertEquals(PerPlayer.seedFor(42L, A), PerPlayer.seedFor(42L, A));
        assertNotEquals(PerPlayer.seedFor(42L, A), PerPlayer.seedFor(42L, B));
        assertNotEquals(PerPlayer.seedFor(42L, A), PerPlayer.seedFor(43L, A));
    }
}
