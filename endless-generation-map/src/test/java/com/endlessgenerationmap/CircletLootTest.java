package com.endlessgenerationmap;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CircletLootTest {
    private static final Map<String, Float> CHANCES = Map.of("exampledungeon:chests/vault", 0.1f);

    @Test void dropsWhenTheRollIsUnderTheTablesChance() {
        assertTrue(CircletLoot.drops("exampledungeon:chests/vault", CHANCES, 0.05));
        assertFalse(CircletLoot.drops("exampledungeon:chests/vault", CHANCES, 0.1));
    }

    @Test void otherTablesNeverDropIt() {
        assertFalse(CircletLoot.drops("exampledungeon:chests/supplies", CHANCES, 0.0));
        assertFalse(CircletLoot.drops(null, CHANCES, 0.0));
    }
}
