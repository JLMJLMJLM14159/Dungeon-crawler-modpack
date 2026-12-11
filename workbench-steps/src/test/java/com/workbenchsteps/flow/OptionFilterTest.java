package com.workbenchsteps.flow;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class OptionFilterTest {
    private static final List<String> BLADES = List.of("Sword Blade", "Katana Blade", "Longsword Blade", "Rapier Blade");

    @Test
    void blankReturnsAll() {
        assertEquals(BLADES, OptionFilter.filter(BLADES, Function.identity(), "  "));
        assertEquals(BLADES, OptionFilter.filter(BLADES, Function.identity(), null));
    }

    @Test
    void matchesWordsInAnyOrder() {
        assertEquals(List.of("Katana Blade"), OptionFilter.filter(BLADES, Function.identity(), "blade KAT"));
    }

    @Test
    void partialWordMatches() {
        assertEquals(List.of("Sword Blade", "Longsword Blade"), OptionFilter.filter(BLADES, Function.identity(), "sword"));
    }

    @Test
    void noMatchEmpty() {
        assertTrue(OptionFilter.filter(BLADES, Function.identity(), "zzz").isEmpty());
    }
}
