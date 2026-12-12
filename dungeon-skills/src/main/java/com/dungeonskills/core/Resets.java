package com.dungeonskills.core;

import java.util.Set;

/** Which ways out of a run end it for you (and so reset your temporary trees). */
public final class Resets {
    private static final Set<String> RESET = Set.of("GAVE_UP", "KICKED", "LEFT_PARTY", "LEFT_DUNGEON", "RUN_OVER");

    private Resets() {}

    /** @param leftReason the name of EG's {@code DungeonRunEvent.Left.Reason} */
    public static boolean resetsOn(String leftReason) {
        return RESET.contains(leftReason);
    }

    /** Back at the base after a run ended without a Left event (a solo death, the last co-op death, or the run ending
     * while you were offline): clear the trees, unless you're still a member of some run (a dead co-op member is). */
    public static boolean clearAtBase(boolean memberOfARun) {
        return !memberOfARun;
    }
}
