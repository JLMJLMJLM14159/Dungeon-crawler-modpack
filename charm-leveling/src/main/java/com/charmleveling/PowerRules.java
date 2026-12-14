package com.charmleveling;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** How strong a levelled ring or charm is (plain Java, tested). */
public final class PowerRules {
    private PowerRules() {}

    /** 1 + level x share: level 10 at 0.02 a level is 1.2 (20% stronger). */
    public static double power(int level, double perLevel) {
        return 1.0 + Math.max(0, level) * Math.max(0.0, perLevel);
    }

    /** "item_id=share" lines; lines that don't parse are skipped. */
    public static Map<String, Double> overrides(List<? extends String> lines) {
        Map<String, Double> out = new HashMap<>();
        for (String line : lines) {
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String id = line.substring(0, eq).trim();
            if (id.isEmpty()) continue;
            try {
                out.put(id, Double.parseDouble(line.substring(eq + 1).trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static double share(Map<String, Double> overrides, String itemId, double fallback) {
        return overrides.getOrDefault(itemId, fallback);
    }
}
