package com.baseshop.core;

import com.baseshop.core.ModularPricing.MaterialItem;
import com.baseshop.core.ModularPricing.Part;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

class ModularPricingTest {
    private static OptionalDouble of(Map<String, Double> m, String k) {
        return m.containsKey(k) ? OptionalDouble.of(m.get(k)) : OptionalDouble.empty();
    }

    @Test
    void partsTimesMaterialPrice() {
        Map<String, Double> units = Map.of("iron", 3.0, "oak", 0.5);
        OptionalDouble p = ModularPricing.price(List.of(new Part("iron", 2), new Part("oak", 1)), k -> of(units, k));
        assertEquals(6.5, p.getAsDouble(), 1e-12);
    }

    @Test
    void unitPriceIsCheapestPerMaterialUnit() {
        Map<String, Double> items = Map.of("iron_block", 27.0, "iron_ingot", 3.5);
        OptionalDouble u = ModularPricing.unitPrice(List.of(new MaterialItem("iron_block", 9), new MaterialItem("iron_ingot", 1)),
                k -> of(items, k));
        assertEquals(3.0, u.getAsDouble(), 1e-12);
    }

    @Test
    void unpricedMaterialMeansNoPrice() {
        assertTrue(ModularPricing.price(List.of(new Part("iron", 2), new Part("mystery", 1)),
                k -> of(Map.of("iron", 3.0), k)).isEmpty());
    }

    @Test
    void noMaterialPartsMeansNoPrice() {
        assertTrue(ModularPricing.price(List.of(new Part(null, 0)), k -> OptionalDouble.of(1)).isEmpty());
    }

    @Test
    void zeroCostPartsAreSkipped() {
        OptionalDouble p = ModularPricing.price(List.of(new Part("iron", 2), new Part("mystery", 0)),
                k -> of(Map.of("iron", 3.0), k));
        assertEquals(6.0, p.getAsDouble(), 1e-12);
    }
}
