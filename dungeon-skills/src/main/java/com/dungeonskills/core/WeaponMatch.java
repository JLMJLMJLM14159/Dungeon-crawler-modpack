package com.dungeonskills.core;

import java.util.List;
import java.util.Set;

/** Whether the item in hand is one of a weapon bonus's weapons. */
public final class WeaponMatch {
    private WeaponMatch() {}

    /**
     * @param weapons     "#namespace:tag" for an item tag; anything else is a Truly Modular module name, with or
     *                    without "blade_" ("greatsword" or "blade_greatsword")
     * @param moduleNames the Truly Modular modules the item is made of (empty for other items)
     * @param itemTags    the item's tag ids ("minecraft:bows")
     */
    public static boolean matches(List<String> weapons, Set<String> moduleNames, Set<String> itemTags) {
        for (String w : weapons) {
            if (w.startsWith("#")) {
                if (itemTags.contains(w.substring(1))) return true;
            } else if (moduleNames.contains(w) || moduleNames.contains("blade_" + w)) {
                return true;
            }
        }
        return false;
    }
}
