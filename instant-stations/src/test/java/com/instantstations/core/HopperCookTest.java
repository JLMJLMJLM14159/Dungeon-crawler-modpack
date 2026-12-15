package com.instantstations.core;

import com.instantstations.core.Cook.Recipe;
import com.instantstations.core.Cook.Stack;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HopperCookTest {
    static final Map<String, Recipe<String>> RECIPES = Map.of("ore", new Recipe<>("ingot", 1, 200, 0.7f));
    static final Map<String, Integer> BURN = Map.of("coal", 1600, "lava", 20000);

    static Stack<String> s(String item, int count) { return new Stack<>(item, count, false); }

    static HopperCook.Result<String> run(Stack<String> in, Stack<String> fuel, Stack<String> out, int credit) {
        return HopperCook.furnace(in, fuel, out, credit, RECIPES::get, k -> BURN.getOrDefault(k, 0),
                k -> k.equals("lava") ? "bucket" : null, k -> 64);
    }

    @Test void cooksEverythingAtOnce() {
        HopperCook.Result<String> r = run(s("ore", 3), s("coal", 1), null, 0);
        assertNull(r.input());
        assertNull(r.fuel());
        assertEquals(s("ingot", 3), r.output());
        assertEquals(1000, r.credit());
        assertEquals(3, r.cooked());
        assertTrue(r.spill().isEmpty());
    }

    @Test void leftoverFuelIsUsedBeforeANewPiece() {
        HopperCook.Result<String> r = run(s("ore", 2), s("coal", 1), null, 400);
        assertEquals(s("coal", 1), r.fuel());
        assertEquals(0, r.credit());
        assertEquals(s("ingot", 2), r.output());
    }

    @Test void stopsWhenTheOutputIsFull() {
        HopperCook.Result<String> r = run(s("ore", 5), s("coal", 1), s("ingot", 62), 0);
        assertEquals(s("ore", 3), r.input());
        assertEquals(s("ingot", 64), r.output());
        assertEquals(2, r.cooked());
    }

    @Test void somethingElseInTheOutputBlocksIt() {
        HopperCook.Result<String> r = run(s("ore", 5), s("coal", 1), s("stone", 1), 0);
        assertEquals(s("ore", 5), r.input());
        assertEquals(s("coal", 1), r.fuel());
        assertEquals(0, r.cooked());
    }

    @Test void emptyBucketGoesBackInTheFuelSlot() {
        HopperCook.Result<String> r = run(s("ore", 1), s("lava", 1), null, 0);
        assertEquals(s("bucket", 1), r.fuel());
        assertTrue(r.spill().isEmpty());
    }

    @Test void emptyBucketSpillsWhenTheFuelSlotIsStillFull() {
        HopperCook.Result<String> r = HopperCook.furnace(s("ore", 1), s("lava", 2), null, 0, RECIPES::get,
                k -> BURN.getOrDefault(k, 0), k -> k.equals("lava") ? "bucket" : null, k -> 64);
        assertEquals(s("lava", 1), r.fuel());
        assertEquals(List.of(s("bucket", 1)), r.spill());
    }

    @Test void noRecipeNoChange() {
        HopperCook.Result<String> r = run(s("dirt", 4), s("coal", 1), null, 0);
        assertEquals(s("dirt", 4), r.input());
        assertEquals(s("coal", 1), r.fuel());
        assertEquals(0, r.cooked());
    }
}
