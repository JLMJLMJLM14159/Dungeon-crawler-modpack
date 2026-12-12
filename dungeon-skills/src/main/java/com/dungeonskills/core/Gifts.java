package com.dungeonskills.core;

/** Items handed over when a class or subclass is picked. */
public final class Gifts {
    private Gifts() {}

    /** How many times to hand the gift over: once per newly unlocked skill, and only when the player picked it
     * (Pufferfish also reports counts on join and /reload, which must not give anything). */
    public static int toGive(int before, int after, boolean action) {
        return action ? Math.max(0, after - before) : 0;
    }

    /** "hotbar.0" to "hotbar.8" → 0-8; anything else → -1. */
    public static int hotbarIndex(String slot) {
        if (!slot.startsWith("hotbar.")) return -1;
        try {
            int i = Integer.parseInt(slot.substring(7));
            return i >= 0 && i <= 8 ? i : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** "curios:ring" → "ring"; anything else → null. */
    public static String curiosSlot(String slot) {
        return slot.startsWith("curios:") ? slot.substring(7) : null;
    }
}
