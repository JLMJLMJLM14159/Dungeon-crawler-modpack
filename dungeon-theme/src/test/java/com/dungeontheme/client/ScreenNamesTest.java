package com.dungeontheme.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ScreenNamesTest {
    @Test
    void fullAndSimpleNamesMatch() {
        assertTrue(ScreenNames.matches(List.of("a.b.BenchScreen"), "a.b.BenchScreen"));
        assertTrue(ScreenNames.matches(List.of("BenchScreen"), "a.b.BenchScreen"));
        assertFalse(ScreenNames.matches(List.of("Bench"), "a.b.BenchScreen"));
    }

    @Test
    void starMatchesAPackage() {
        assertTrue(ScreenNames.matches(List.of("vazkii.patchouli.*"), "vazkii.patchouli.client.book.gui.GuiBookEntry"));
        assertFalse(ScreenNames.matches(List.of("vazkii.patchouli.*"), "vazkii.other.Screen"));
    }

    @Test
    void nestedClassSimpleName() {
        assertTrue(ScreenNames.matches(List.of("Inner"), "a.Outer$Inner"));
    }
}
