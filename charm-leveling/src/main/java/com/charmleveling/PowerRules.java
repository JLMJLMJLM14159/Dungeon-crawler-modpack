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

    /**
     * "effect=share" lines (e.g. "dash=0.01"); lines that don't parse are skipped. Old Mana Charms 1.x item ids
     * ("manacharms:dash_ring=0.01") count as their effect.
     */
    public static Map<String, Double> overrides(List<? extends String> lines) {
        Map<String, Double> out = new HashMap<>();
        for (String line : lines) {
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String id = effectId(line.substring(0, eq).trim());
            if (id.isEmpty()) continue;
            try {
                out.put(id, Double.parseDouble(line.substring(eq + 1).trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static double share(Map<String, Double> overrides, String effectId, double fallback) {
        return overrides.getOrDefault(effectId, fallback);
    }

    /** "manacharms:dash_ring" → "dash", "manacharms:mana_crystal" → "mana_crystal"; anything else as it is. */
    static String effectId(String id) {
        if (!id.startsWith("manacharms:")) return id;
        String path = id.substring("manacharms:".length());
        if (path.endsWith("_ring")) return path.substring(0, path.length() - "_ring".length());
        if (path.endsWith("_charm")) return path.substring(0, path.length() - "_charm".length());
        return path;
    }
}
