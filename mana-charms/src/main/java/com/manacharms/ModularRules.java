package com.manacharms;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Plain rules for modular rings and charms, kept free of Minecraft so they can be tested on their own. */
public final class ModularRules {
    private ModularRules() {}

    /** Config entries "effect=item_id" to stone item id → effect. Bad entries are skipped. */
    public static Map<String, Effect> parseStones(List<String> entries) {
        Map<String, Effect> out = new HashMap<>();
        for (String entry : entries) {
            String[] kv = entry.split("=", 2);
            if (kv.length != 2) continue;
            Effect effect = Effect.byId(kv[0]);
            String item = kv[1].trim();
            if (effect != null && !item.isEmpty()) out.put(item, effect);
        }
        return out;
    }

    /** Config entries "material=bonus" (0.2 = +20%) to material key → bonus. Bad entries are skipped. */
    public static Map<String, Double> parseBands(List<String> entries) {
        Map<String, Double> out = new HashMap<>();
        for (String entry : entries) {
            String[] kv = entry.split("=", 2);
            if (kv.length != 2) continue;
            try {
                out.put(kv[0].trim(), Double.parseDouble(kv[1].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    /** The effect a stone gives in a ring ({@code ring}) or a charm, or null (no stone, unknown, wrong kind). */
    @Nullable
    public static Effect effectFor(Map<String, Effect> stones, @Nullable String stoneItem, boolean ring) {
        if (stoneItem == null) return null;
        Effect effect = stones.get(stoneItem);
        return effect != null && effect.ring() == ring ? effect : null;
    }

    /** The power bonus of a band or necklace material (0.2 = +20%); 0 if unknown. */
    public static double bandBonus(Map<String, Double> bands, @Nullable String material) {
        return material == null ? 0 : bands.getOrDefault(material, 0.0);
    }

    /** Only one of each effect can be worn; a ring or charm with no effect can always be worn. */
    /** An old item is only swapped for a modular one that has its effect (bad config or missing modules: keep the old one). */
    public static boolean keepsEffect(Effect expected, @Nullable Effect built) {
        return expected == built;
    }

    public static boolean canWear(Collection<Effect> wornElsewhere, @Nullable Effect effect) {
        return effect == null || !wornElsewhere.contains(effect);
    }
}
