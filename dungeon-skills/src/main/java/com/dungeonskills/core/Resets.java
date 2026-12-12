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
}
