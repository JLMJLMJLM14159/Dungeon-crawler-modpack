package com.baseshop.core;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class PriceGraphTest {
    private static Option o(String item) { return new Option(item, null); }

    private static List<Option> slot(Option... options) { return List.of(options); }

    private static Recipe r(String id, String output, int count, List<List<Option>> slots) {
        return new Recipe(id, "minecraft:crafting_shaped", slots, output, count);
    }

    private static List<List<Option>> times(int n, List<Option> s) {
        List<List<Option>> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(s);
        return out;
    }

    @Test
    void rawItemKeepsItsPrice() {
        PriceResult res = PriceGraph.solve(Map.of("string", 5.0), List.of());
        assertEquals(5.0, res.prices().get("string"));
        assertEquals("raw", res.source().get("string"));
    }

    @Test
    void craftedIsSumOfInputsOverCount() {
        PriceResult res = PriceGraph.solve(Map.of("plank", 1.0),
                List.of(r("sticks", "stick", 4, times(2, slot(o("plank"))))));
        assertEquals(0.5, res.prices().get("stick"), 1e-12);
    }

    @Test
    void cheapestOptionPerSlot() {
        PriceResult res = PriceGraph.solve(Map.of("plank", 1.0, "bamboo", 0.25),
                List.of(r("thing", "thing", 1, List.of(slot(o("plank"), o("bamboo"))))));
        assertEquals(0.25, res.prices().get("thing"), 1e-12);
    }

    @Test
    void cheapestRecipeWins() {
        PriceResult res = PriceGraph.solve(Map.of("a", 3.0, "b", 2.0), List.of(
                r("torch_a", "torch", 1, List.of(slot(o("a")))),
                r("torch_b", "torch", 1, List.of(slot(o("b"))))));
        assertEquals(2.0, res.prices().get("torch"), 1e-12);
        assertEquals("torch_b", res.source().get("torch"));
    }

    @Test
    void ingotBlockLoopIsConsistent() {
        PriceResult res = PriceGraph.solve(Map.of("raw_iron", 8.0), List.of(
                new Recipe("smelt", "minecraft:smelting", List.of(slot(o("raw_iron"))), "iron_ingot", 1),
                r("block", "iron_block", 1, times(9, slot(o("iron_ingot")))),
                r("unblock", "iron_ingot", 9, List.of(slot(o("iron_block"))))));
        assertEquals(8.0, res.prices().get("iron_ingot"), 1e-9);
        assertEquals(72.0, res.prices().get("iron_block"), 1e-9);
        assertTrue(res.loops().isEmpty());
    }

    @Test
    void remainderIsSubtracted() {
        List<List<Option>> slots = new ArrayList<>();
        slots.addAll(times(3, slot(new Option("milk_bucket", "bucket"))));
        slots.addAll(times(2, slot(o("sugar"))));
        slots.add(slot(o("egg")));
        slots.addAll(times(3, slot(o("wheat"))));
        PriceResult res = PriceGraph.solve(
                Map.of("milk_bucket", 12.0, "bucket", 9.0, "sugar", 1.0, "egg", 1.0, "wheat", 1.0),
                List.of(r("cake", "cake", 1, slots)));
        assertEquals(15.0, res.prices().get("cake"), 1e-9);
    }

    @Test
    void negativeCostClampsAtZero() {
        PriceResult res = PriceGraph.solve(Map.of("cheap", 1.0, "gem", 5.0),
                List.of(r("odd", "odd", 1, List.of(slot(new Option("cheap", "gem"))))));
        assertEquals(0.0, res.prices().get("odd"), 1e-12);
    }

    @Test
    void itemWithNoRouteHasNoPrice() {
        PriceResult res = PriceGraph.solve(Map.of("plank", 1.0),
                List.of(r("x", "gizmo", 1, List.of(slot(o("plank")), slot(o("unobtainium"))))));
        assertFalse(res.prices().containsKey("gizmo"));
    }

    @Test
    void rawBeatenByRecipeIsReported() {
        PriceResult res = PriceGraph.solve(Map.of("netherite_scrap", 600.0, "ancient_debris", 500.0),
                List.of(new Recipe("debris", "minecraft:smelting", List.of(slot(o("ancient_debris"))), "netherite_scrap", 1)));
        assertEquals(500.0, res.prices().get("netherite_scrap"), 1e-9);
        assertEquals(List.of("netherite_scrap"), res.rawBeaten());
    }

    @Test
    void freeLoopIsLeftUnpricedAndReported() {
        PriceResult res = PriceGraph.solve(Map.of("x", 10.0),
                List.of(r("dup", "x", 2, List.of(slot(o("x"))))));
        assertFalse(res.prices().containsKey("x"));
        assertTrue(res.loops().contains("x"));
    }

    @Test
    void noRecipeIsProfitable() {
        Random rnd = new Random(42);
        for (int g = 0; g < 200; g++) {
            Map<String, Double> raw = new HashMap<>();
            for (int i = 0; i < 10; i++) raw.put("i" + i, 0.01 + rnd.nextDouble() * 100);
            List<Recipe> recipes = new ArrayList<>();
            for (int k = 0; k < 40; k++) {
                int slots = 1 + rnd.nextInt(4);
                List<List<Option>> s = new ArrayList<>();
                for (int j = 0; j < slots; j++) {
                    String rem = rnd.nextInt(5) == 0 ? "i" + rnd.nextInt(30) : null;
                    s.add(List.of(new Option("i" + rnd.nextInt(30), rem), new Option("i" + rnd.nextInt(30), null)));
                }
                recipes.add(new Recipe("r" + k, "t", s, "i" + rnd.nextInt(30), 1 + rnd.nextInt(8)));
            }
            PriceResult res = PriceGraph.solve(raw, recipes);
            Map<String, Double> p = res.prices();
            for (Recipe rc : recipes) {
                if (!p.containsKey(rc.output())) continue;
                double in = 0;
                boolean ok = true;
                for (List<Option> sl : rc.slots()) {
                    Option best = null;
                    for (Option op : sl)
                        if (p.containsKey(op.item()) && (best == null || p.get(op.item()) < p.get(best.item()))) best = op;
                    if (best == null) { ok = false; break; }
                    in += p.get(best.item());
                    if (best.remainder() != null && p.containsKey(best.remainder())) in -= p.get(best.remainder());
                }
                if (!ok) continue;
                assertTrue(p.get(rc.output()) * rc.count() <= in + 1e-6,
                        "graph " + g + " recipe " + rc.id() + ": " + p.get(rc.output()) * rc.count() + " > " + in);
            }
        }
    }

    @Test
    void rawItemCheaperThanItsLeftoverIsReported() {
        PriceResult res = PriceGraph.solve(Map.of("milk_bucket", 9.5, "raw_iron", 8.0, "sugar", 1.0), List.of(
                new Recipe("smelt", "minecraft:smelting", List.of(slot(o("raw_iron"))), "iron_ingot", 1),
                r("bucket", "bucket", 1, times(3, slot(o("iron_ingot")))),
                r("sweet", "sweet_milk", 1, List.of(slot(new Option("milk_bucket", "bucket")), slot(o("sugar"))))));
        assertEquals(List.of("milk_bucket"), res.belowLeftover());
    }

    @Test
    void craftedItemIsNeverWorthLessThanWhatItLeavesBehind() {
        // A mod recipe makes a filled bucket from wheat: using it in a cake must not hand back a $24 bucket for $1.
        PriceResult res = PriceGraph.solve(Map.of("bucket", 24.0, "wheat", 1.0, "sugar", 1.0), List.of(
                r("fill", "filled", 1, List.of(slot(o("wheat")))),
                r("cake", "cake", 1, List.of(slot(new Option("filled", "bucket")), slot(o("sugar"))))));
        assertTrue(res.prices().get("bucket") <= res.prices().get("filled") + 1e-9);
        assertEquals(List.of("bucket"), res.rawBeaten());
    }
}
