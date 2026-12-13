package com.deeppockets.core;

import com.deeppockets.core.SortOrder.Group;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SortOrderTest {
    @Test void groupsComeInOrder() {
        assertTrue(SortOrder.compare(Group.WEAPON, "Zzz", 0, Group.BLOCK, "Aaa", 0) < 0);
    }

    @Test void sameGroupByName() {
        assertTrue(SortOrder.compare(Group.FOOD, "Apple", 0, Group.FOOD, "bread", 0) < 0);
        assertTrue(SortOrder.compare(Group.FOOD, "bread", 0, Group.FOOD, "Apple", 0) > 0);
    }

    @Test void sameNameMostWornFirst() {
        assertTrue(SortOrder.compare(Group.WEAPON, "Iron Sword", 90, Group.WEAPON, "Iron Sword", 10) < 0);
    }

    @Test void equalIsZero() {
        assertEquals(0, SortOrder.compare(Group.OTHER, "Thing", 3, Group.OTHER, "thing", 3));
    }
}
