package com.baseshop.core;

import org.junit.jupiter.api.Test;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class SellCheckTest {
    // Stand-in for ItemStack.isSameItemSameTags: "sword|sharpness5" style ids, item and tags both in the string.
    private static boolean same(String a, String b) { return Objects.equals(a, b); }

    @Test
    void anotherItemNowIsRefused() {
        assertFalse(SellCheck.stillThere("minecraft:stick", 64, "minecraft:diamond", 1, SellCheckTest::same));
    }

    @Test
    void sameItemWithOtherTagsIsRefused() {
        assertFalse(SellCheck.stillThere("sword|sharpness1", 1, "sword|sharpness5", 1, SellCheckTest::same));
    }

    @Test
    void fewerThanAskedIsRefused() {
        assertFalse(SellCheck.stillThere("diamond", 3, "diamond", 5, SellCheckTest::same));
    }

    @Test
    void emptySlotIsRefused() {
        assertFalse(SellCheck.stillThere(null, 0, "diamond", 1, SellCheckTest::same));
    }

    @Test
    void sameItemIsFine() {
        assertTrue(SellCheck.stillThere("diamond", 5, "diamond", 5, SellCheckTest::same));
    }
}
