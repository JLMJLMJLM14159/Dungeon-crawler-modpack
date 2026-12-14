package com.instantstations.core;

import com.instantstations.core.Cook.Stack;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BrewTest {
    static String out(String bottle, String ingredient) {
        if (bottle.equals("water") && ingredient.equals("wart")) return "awkward";
        if (bottle.equals("awkward") && ingredient.equals("sugar")) return "swift";
        return null;
    }

    static Stack<String> s(String item, int count) { return new Stack<>(item, count, false); }

    static Brew.Result<String> run(List<Stack<String>> bottles, Stack<String> ing, Stack<String> fuel, int brews) {
        return Brew.run(bottles, ing, fuel, brews, BrewTest::out, "blaze");
    }

    @Test void oneBrewPerIngredient() {
        Brew.Result<String> r = run(List.of(s("water", 1), s("water", 1), s("water", 1)), s("wart", 1), s("blaze", 1), 0);
        assertEquals(List.of(s("awkward", 1), s("awkward", 1), s("awkward", 1)), r.bottles());
        assertNull(r.ingredient());
        assertNull(r.fuel());
        assertEquals(19, r.brews());
    }

    @Test void keepsBrewingWhileTheIngredientStillChangesABottle() {
        Brew.Result<String> r = run(Arrays.asList(s("water", 1), null, null), s("wart", 5), null, 3);
        assertEquals(s("awkward", 1), r.bottles().get(0));
        assertEquals(4, r.ingredient().count());
        assertEquals(2, r.brews());
    }

    @Test void noChangeNoFuelUsed() {
        Brew.Result<String> r = run(Arrays.asList(s("water", 1), null, null), s("sugar", 2), s("blaze", 1), 0);
        assertEquals(s("water", 1), r.bottles().get(0));
        assertEquals(2, r.ingredient().count());
        assertEquals(1, r.fuel().count());
        assertEquals(0, r.brews());
    }

    @Test void noFuelNoBrew() {
        Brew.Result<String> r = run(Arrays.asList(s("water", 1), null, null), s("wart", 1), null, 0);
        assertEquals(s("water", 1), r.bottles().get(0));
        assertEquals(1, r.ingredient().count());
    }

    @Test void tempIngredientMakesTempPotion() {
        Brew.Result<String> r = run(Arrays.asList(s("water", 1), null, null), new Stack<>("wart", 1, true), null, 5);
        assertTrue(r.bottles().get(0).temp());
    }
}
