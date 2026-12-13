package com.deeppockets.core;

/** How the pockets panel is ordered: by kind of item, then name A–Z, then most worn first. */
public final class SortOrder {
    public enum Group { WEAPON, ARMOUR, TOOL, AMMO, FOOD, POTION, CHARM, MATERIAL, BLOCK, OTHER }

    private SortOrder() {}

    public static int compare(Group ga, String nameA, int wornA, Group gb, String nameB, int wornB) {
        int c = Integer.compare(ga.ordinal(), gb.ordinal());
        if (c != 0) return c;
        c = String.CASE_INSENSITIVE_ORDER.compare(nameA, nameB);
        if (c != 0) return c;
        return Integer.compare(wornB, wornA);
    }
}
