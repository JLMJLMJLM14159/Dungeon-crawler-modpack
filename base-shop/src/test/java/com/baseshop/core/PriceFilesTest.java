package com.baseshop.core;

import com.baseshop.core.PriceFiles.RawPrices;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PriceFilesTest {
    @Test
    void tagsAndItemsAreSplit() {
        RawPrices r = PriceFiles.parseRaw("""
                {"prices": {"minecraft:string": 5, "#minecraft:logs": 2},
                 "not_for_sale": ["minecraft:netherite_scrap"]}""");
        assertEquals(Map.of("minecraft:string", 5.0), r.items());
        assertEquals(Map.of("minecraft:logs", 2.0), r.tags());
        assertEquals(Set.of("minecraft:netherite_scrap"), r.notForSale());
        assertTrue(r.errors().isEmpty());
    }

    @Test
    void badPricesAreSkippedAndReported() {
        RawPrices r = PriceFiles.parseRaw("{\"prices\": {\"a:x\": \"lots\", \"a:y\": -1, \"a:z\": 3}}");
        assertEquals(Map.of("a:z", 3.0), r.items());
        assertEquals(2, r.errors().size());
    }

    @Test
    void brokenJsonGivesOneError() {
        RawPrices r = PriceFiles.parseRaw("{ not json");
        assertTrue(r.items().isEmpty());
        assertEquals(1, r.errors().size());
    }

    @Test
    void itemOverridesTagAndCheaperTagWins() {
        RawPrices r = new RawPrices(Map.of("m:oak_log", 1.5), Map.of("m:logs", 2.0, "m:burnable", 0.5), Set.of(), List.of(), List.of());
        Map<String, List<String>> tags = Map.of("m:logs", List.of("m:oak_log", "m:birch_log"),
                "m:burnable", List.of("m:birch_log"));
        Map<String, Double> p = PriceFiles.resolve(r, t -> tags.getOrDefault(t, List.of()));
        assertEquals(1.5, p.get("m:oak_log"));
        assertEquals(0.5, p.get("m:birch_log"));
    }

    @Test
    void enchantOverrides() {
        assertEquals(Map.of("minecraft:sharpness", 8.0), PriceFiles.parseEnchants("{\"minecraft:sharpness\": 8}"));
        assertEquals(Map.of(), PriceFiles.parseEnchants("{}"));
    }

    @Test
    void conversionsBecomeRecipes() {
        RawPrices r = PriceFiles.parseRaw("""
                {"prices": {},
                 "conversions": [
                   {"inputs": ["minecraft:bucket", "minecraft:cod"], "output": "minecraft:cod_bucket"},
                   {"inputs": ["minecraft:white_concrete_powder"], "output": "minecraft:white_concrete", "count": 1},
                   {"inputs": [], "output": "a:bad"}]}""");
        assertEquals(2, r.conversions().size());
        Recipe cod = r.conversions().get(0);
        assertEquals("minecraft:cod_bucket", cod.output());
        assertEquals(1, cod.count());
        assertEquals("baseshop:conversion", cod.type());
        assertEquals(List.of(List.of(new Option("minecraft:bucket", null)), List.of(new Option("minecraft:cod", null))), cod.slots());
        assertEquals(1, r.errors().size());
    }

    @Test
    void forSaleListLimitsWhatCanBeBought() {
        RawPrices r = PriceFiles.parseRaw("""
                {"prices": {"m:string": 2, "m:bone": 1, "m:scrap": 9},
                 "for_sale": ["m:string", "m:scrap"], "not_for_sale": ["m:scrap"]}""");
        assertTrue(r.canBuy("m:string"));
        assertFalse(r.canBuy("m:bone"));
        assertFalse(r.canBuy("m:scrap"));
    }

    @Test
    void withoutForSaleListEverythingNotExcludedCanBeBought() {
        RawPrices r = PriceFiles.parseRaw("{\"prices\": {\"m:bone\": 1}, \"not_for_sale\": [\"m:x\"]}");
        assertTrue(r.canBuy("m:bone"));
        assertFalse(r.canBuy("m:x"));
    }

    @Test
    void malformedConversionsAreSkippedNotThrown() {
        RawPrices r = PriceFiles.parseRaw("""
                {"conversions": [{"inputs": ["a:x"], "output": {"no": 1}},
                                 {"inputs": ["a:x"], "output": "a:y", "count": "two"},
                                 {"inputs": [["a:x"]], "output": "a:y"},
                                 {"inputs": ["a:x"], "output": "a:z"}]}""");
        assertEquals(1, r.conversions().size());
        assertEquals(3, r.errors().size());
    }
}
