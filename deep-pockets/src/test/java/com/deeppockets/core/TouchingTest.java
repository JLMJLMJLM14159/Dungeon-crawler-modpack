package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TouchingTest {
    private static Touching.Pos p(int x, int y, int z) { return new Touching.Pos(x, y, z); }

    @Test void aLockboxOnAnyOfTheSixSidesCounts() {
        for (Touching.Pos side : List.of(p(1, 0, 0), p(-1, 0, 0), p(0, 1, 0), p(0, -1, 0), p(0, 0, 1), p(0, 0, -1)))
            assertTrue(Touching.any(List.of(p(0, 0, 0)), Set.of(side)::contains), side.toString());
    }

    @Test void diagonalOrFurtherAwayDoesNotCount() {
        assertFalse(Touching.any(List.of(p(0, 0, 0)), Set.of(p(1, 1, 0), p(2, 0, 0), p(1, 0, 1))::contains));
    }

    @Test void eitherHalfOfADoubleChestCounts() {
        assertTrue(Touching.any(List.of(p(0, 0, 0), p(1, 0, 0)), Set.of(p(2, 0, 0))::contains));
    }

    @Test void nothingAroundIsNotTouching() {
        assertFalse(Touching.any(List.of(p(5, 64, -3)), pos -> false));
    }
}
