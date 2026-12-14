package com.deeppockets.core;

/** Which mined blocks drop Safe items. */
public final class BlockDrops {
    private BlockDrops() {}

    /**
     * In a run, everything a block drops when a player breaks it is Safe, except what a container (chest, barrel, ...)
     * spills: breaking one mustn't turn its loot Safe.
     */
    public static boolean safe(boolean inRun, boolean holdsItems) {
        return inRun && !holdsItems;
    }
}
