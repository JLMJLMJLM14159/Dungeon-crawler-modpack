package com.instantstations.core;

import com.instantstations.core.Cook.Recipe;
import com.instantstations.core.Cook.Result;
import com.instantstations.core.Cook.Stack;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CookTest {
    static final Map<String, Recipe<String>> RECIPES = Map.of(
            "ore", new Recipe<>("ingot", 1, 200, 0.7f));
    static final Map<String, Integer> BURN = Map.of("coal", 1600, "lava", 20000);

    static List<Stack<String>> slots(Stack<String>... s) {
        List<Stack<String>> list = new ArrayList<>(Arrays.asList(s));
        while (list.size() < 9) list.add(null);
        return list;
    }

    static Stack<String> s(String item, int count) { return new Stack<>(item, count, false); }

    static Result<String> run(List<Stack<String>> in, Stack<String> fuel, int credit, List<Stack<String>> out) {
        return Cook.run(in, fuel, credit, out, RECIPES::get, k -> BURN.getOrDefault(k, 0),
                k -> k.equals("lava") ? "bucket" : null, k -> 64);
    }

    static int count(List<Stack<String>> l, String item, boolean temp) {
        return l.stream().filter(x -> x != null && x.item().equals(item) && x.temp() == temp).mapToInt(Stack::count).sum();
    }

    @Test void coalCoversEight() {
        Result<String> r = run(slots(s("ore", 10)), s("coal", 1), 0, slots());
        assertEquals(8, count(r.outputs(), "ingot", false));
        assertEquals(2, count(r.inputs(), "ore", false));
        assertEquals(0, r.credit());
        assertNull(r.fuel());
    }

    @Test void leftoverCreditKept() {
        Result<String> r = run(slots(s("ore", 3)), s("coal", 1), 0, slots());
        assertEquals(3, count(r.outputs(), "ingot", false));
        assertEquals(1000, r.credit());
        assertNull(r.fuel());
        assertEquals(0, count(r.inputs(), "ore", false));
    }

    @Test void burnsFuelOnlyWhenNeeded() {
        Result<String> r = run(slots(s("ore", 2)), s("coal", 5), 400, slots());
        assertEquals(5, r.fuel().count());
        assertEquals(0, r.credit());
        assertEquals(2, count(r.outputs(), "ingot", false));
    }

    @Test void stopsWhenFuelRunsOut() {
        Result<String> r = run(slots(s("ore", 5)), null, 600, slots());
        assertEquals(3, count(r.outputs(), "ingot", false));
        assertEquals(2, count(r.inputs(), "ore", false));
        assertEquals(0, r.credit());
    }

    @Test void stopsWhenOutputFull() {
        List<Stack<String>> full = new ArrayList<>();
        for (int i = 0; i < 9; i++) full.add(s("dirt", 64));
        Result<String> r = run(slots(s("ore", 5)), s("coal", 1), 0, full);
        assertEquals(5, count(r.inputs(), "ore", false));
        assertEquals(1, r.fuel().count());
        assertEquals(0, r.credit());
        assertEquals(full, r.outputs());
    }

    @Test void outputMergesIntoPartlyFullStackThenStops() {
        List<Stack<String>> out = new ArrayList<>();
        out.add(s("ingot", 62));
        for (int i = 1; i < 9; i++) out.add(s("dirt", 64));
        Result<String> r = run(slots(s("ore", 5)), s("coal", 1), 0, out);
        assertEquals(64, r.outputs().get(0).count());
        assertEquals(3, count(r.inputs(), "ore", false));
        assertEquals(1200, r.credit());
    }

    @Test void noRecipeStays() {
        Result<String> r = run(slots(s("stick", 4)), s("coal", 1), 0, slots());
        assertEquals(4, count(r.inputs(), "stick", false));
        assertEquals(1, r.fuel().count());
        assertEquals(0, r.credit());
    }

    @Test void fuelRemainderReturned() {
        Result<String> r = run(slots(s("ore", 1)), s("lava", 1), 0, slots());
        assertNull(r.fuel());
        assertEquals(List.of(s("bucket", 1)), r.fuelLeftovers());
        assertEquals(19800, r.credit());
    }

    @Test void tempInputGivesTempOutput() {
        Result<String> r = run(slots(new Stack<>("ore", 2, true), s("ore", 3)), s("coal", 1), 0, slots());
        assertEquals(2, count(r.outputs(), "ingot", true));
        assertEquals(3, count(r.outputs(), "ingot", false));
    }

    @Test void xpAdds() {
        Result<String> r = run(slots(s("ore", 3)), s("coal", 1), 0, slots());
        assertEquals(2.1f, r.xp(), 0.0001f);
    }

    @Test void noFuelMeansNoXp() {
        Result<String> r = Cook.run(slots(s("ore", 3)), null, 0, slots(), RECIPES::get, null, k -> null, k -> 64);
        assertEquals(0f, r.xp());
    }

    @Test void noFuelNeededWhenBurnTicksIsNull() {
        Result<String> r = Cook.run(slots(s("ore", 3)), null, 0, slots(), RECIPES::get, null, k -> null, k -> 64);
        assertEquals(3, count(r.outputs(), "ingot", false));
        assertEquals(0, r.credit());
    }
}
