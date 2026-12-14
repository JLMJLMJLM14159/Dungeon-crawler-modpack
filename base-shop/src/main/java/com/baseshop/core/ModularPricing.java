package com.baseshop.core;

import java.util.List;
import java.util.OptionalDouble;
import java.util.function.Function;

/** Truly Modular items: each part costs (material cost x the material's price per unit). */
public final class ModularPricing {
    /** One part of the item; material null when the part has none. */
    public record Part(String material, double cost) {}

    /** An item that counts as {@code valueOfItem} units of a material (an iron block is 9). */
    public record MaterialItem(String item, double valueOfItem) {}

    private ModularPricing() {}

    /** The cheapest price per unit of a material, over the items that count as it. */
    public static OptionalDouble unitPrice(List<MaterialItem> items, Function<String, OptionalDouble> itemPrice) {
        double best = Double.POSITIVE_INFINITY;
        for (MaterialItem m : items) {
            if (m.valueOfItem() <= 0) continue;
            OptionalDouble p = itemPrice.apply(m.item());
            if (p.isPresent()) best = Math.min(best, p.getAsDouble() / m.valueOfItem());
        }
        return best == Double.POSITIVE_INFINITY ? OptionalDouble.empty() : OptionalDouble.of(best);
    }

    /** Sum of the parts; empty when a part's material has no price or nothing has a material. */
    public static OptionalDouble price(List<Part> parts, Function<String, OptionalDouble> unitPrice) {
        double total = 0;
        boolean any = false;
        for (Part p : parts) {
            if (p.material() == null || p.cost() <= 0) continue;
            OptionalDouble u = unitPrice.apply(p.material());
            if (u.isEmpty()) return OptionalDouble.empty();
            total += u.getAsDouble() * p.cost();
            any = true;
        }
        return any ? OptionalDouble.of(total) : OptionalDouble.empty();
    }
}
