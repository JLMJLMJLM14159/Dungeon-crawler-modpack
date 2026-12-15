package com.manacharms;

import java.util.LinkedHashMap;
import java.util.Map;

/** Picks a band material by weight. */
public final class BandPicker {
    /** Loot band weights by default: copper 40, iron 40, gold 15, diamond 4, netherite 1. */
    public static final Map<String, Integer> DEFAULT = defaults();

    private BandPicker() {}

    private static Map<String, Integer> defaults() {
        Map<String, Integer> w = new LinkedHashMap<>();
        w.put("copper", 40);
        w.put("iron", 40);
        w.put("gold", 15);
        w.put("diamond", 4);
        w.put("netherite", 1);
        return java.util.Collections.unmodifiableMap(w);
    }

    public static int total(Map<String, Integer> weights) {
        int sum = 0;
        for (int w : weights.values()) sum += Math.max(0, w);
        return sum;
    }

    /** The material whose weight range holds {@code roll} (0 ≤ roll < total), in the map's order. */
    public static String pick(Map<String, Integer> weights, int roll) {
        String last = "iron";
        for (Map.Entry<String, Integer> e : weights.entrySet()) {
            int w = Math.max(0, e.getValue());
            if (w == 0) continue;
            last = e.getKey();
            if (roll < w) return last;
            roll -= w;
        }
        return last;
    }
}
