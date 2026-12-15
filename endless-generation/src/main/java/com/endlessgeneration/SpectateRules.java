package com.endlessgeneration;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Which teammate a dead co-op member's camera follows. */
public final class SpectateRules {
    private SpectateRules() {}

    /**
     * @param playing teammates still playing, in a fixed order
     * @param current who they're watching now (null if nobody)
     * @param next    whether they asked to switch to the next teammate
     * @return who to watch, or null if nobody is left
     */
    public static @Nullable UUID target(List<UUID> playing, @Nullable UUID current, boolean next) {
        if (playing.isEmpty()) return null;
        int i = current == null ? -1 : playing.indexOf(current);
        if (i < 0) return playing.get(0);
        return next ? playing.get((i + 1) % playing.size()) : current;
    }
}
