package com.baseshop.core;

import java.util.List;
import java.util.Map;

/**
 * What enchantments add to an item's price: price per level x level, so value grows in a straight line and
 * combining two books on an anvil (IV + IV = V) is always worth less than the two books.
 */
public final class EnchantPricing {
    public enum Rarity {
        COMMON(5), UNCOMMON(10), RARE(20), VERY_RARE(40);
        final double perLevel;
        Rarity(double perLevel) { this.perLevel = perLevel; }
    }

    public record Ench(String id, int level, Rarity rarity, boolean treasure, boolean curse) {}

    private EnchantPricing() {}

    /** Sum over the enchantments; {@code perLevelOverrides} (by id) replaces the default per-level price. */
    public static double value(List<Ench> list, Map<String, Double> perLevelOverrides) {
        double total = 0;
        for (Ench e : list) total += perLevel(e, perLevelOverrides) * Math.max(0, e.level());
        return total;
    }

    static double perLevel(Ench e, Map<String, Double> overrides) {
        Double o = overrides.get(e.id());
        if (o != null) return o;
        if (e.curse()) return 0;
        return e.rarity().perLevel * (e.treasure() ? 2 : 1);
    }
}
