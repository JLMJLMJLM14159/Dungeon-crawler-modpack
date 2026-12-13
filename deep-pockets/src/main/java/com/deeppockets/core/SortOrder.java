package com.deeppockets.core;

/** How the pockets panel is ordered: by default by kind of item, then name A–Z, then most worn first. */
public final class SortOrder {
    public enum Group { WEAPON, ARMOUR, TOOL, AMMO, FOOD, POTION, CHARM, MATERIAL, BLOCK, OTHER }

    /** KIND: kind, name, most worn. NAME: name, most worn. COUNT: biggest stack first, then name. OFF: no sorting. */
    public enum Mode { KIND, NAME, COUNT, OFF }

    /** The configured sort: a mode and the order of the kinds (every group exactly once). */
    public record Settings(Mode mode, java.util.List<Group> groups) {
        public static final Settings DEFAULT = new Settings(Mode.KIND, java.util.List.of(Group.values()));

        /** Lenient: an unknown mode means KIND; unknown or repeated group names are skipped; missing groups go last, in the normal order. */
        public static Settings parse(String mode, java.util.List<? extends String> groupNames) {
            Mode m = Mode.KIND;
            for (Mode x : Mode.values()) if (x.name().equalsIgnoreCase(mode == null ? "" : mode.trim())) m = x;
            java.util.LinkedHashSet<Group> order = new java.util.LinkedHashSet<>();
            for (String n : groupNames) {
                for (Group g : Group.values()) if (g.name().equalsIgnoreCase(n == null ? "" : n.trim())) order.add(g);
            }
            order.addAll(java.util.List.of(Group.values()));
            return new Settings(m, java.util.List.copyOf(order));
        }

        public boolean sorts() { return mode != Mode.OFF; }

        public int compare(Group ga, String nameA, int wornA, long countA, Group gb, String nameB, int wornB, long countB) {
            int c = 0;
            if (mode == Mode.KIND) c = Integer.compare(groups.indexOf(ga), groups.indexOf(gb));
            else if (mode == Mode.COUNT) c = Long.compare(countB, countA);
            if (c != 0) return c;
            c = String.CASE_INSENSITIVE_ORDER.compare(nameA, nameB);
            if (c != 0) return c;
            return Integer.compare(wornB, wornA);
        }
    }

    private SortOrder() {}

    public static int compare(Group ga, String nameA, int wornA, Group gb, String nameB, int wornB) {
        int c = Integer.compare(ga.ordinal(), gb.ordinal());
        if (c != 0) return c;
        c = String.CASE_INSENSITIVE_ORDER.compare(nameA, nameB);
        if (c != 0) return c;
        return Integer.compare(wornB, wornA);
    }
}
