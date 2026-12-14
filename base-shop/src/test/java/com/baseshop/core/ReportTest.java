package com.baseshop.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportTest {
    @Test
    void listsEverySection() {
        PriceResult r = new PriceResult(
                Map.of("m:scrap", 500.0, "m:debris", 500.0),
                Map.of("m:scrap", "m:scrap_from_debris", "m:debris", "raw"),
                List.of("m:scrap"), List.of("m:dupe"), List.of("m:milk"));
        String text = Report.render(r, Map.of("m:scrap", 600.0), List.of("m:scrap", "m:debris", "m:gizmo", "m:dupe"),
                Map.of("minecraft:crafting_special_firework_rocket", 1));
        int a = text.indexOf("Priced items: 2");
        int b = text.indexOf("Items with no price");
        int c = text.indexOf("Raw prices beaten by a recipe");
        int d = text.indexOf("Loops that make items from nothing (left unpriced)");
        int e = text.indexOf("Ignored recipe types");
        assertTrue(a >= 0 && a < b && b < c && c < d && d < e, text);
        assertTrue(text.contains("m:gizmo"));
        assertTrue(text.contains("m:scrap: raw $600.00 → $500.00 (m:scrap_from_debris)"), text);
        assertTrue(text.contains("m:dupe"));
        int f = text.indexOf("Raw prices below what they leave behind");
        assertTrue(f > d && f < e, text);
        assertTrue(text.contains("m:milk"));
        assertTrue(text.contains("minecraft:crafting_special_firework_rocket: 1"));
        assertFalse(text.substring(b, c).contains("m:dupe"), "loop items are listed under loops, not twice");
    }

    @Test
    void emptySectionsSayNone() {
        String text = Report.render(new PriceResult(Map.of(), Map.of(), List.of(), List.of(), List.of()), Map.of(), List.of(), Map.of());
        assertEquals(5, text.split("\\(none\\)", -1).length - 1);
    }
}
