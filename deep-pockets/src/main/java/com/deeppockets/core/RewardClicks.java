package com.deeppockets.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** When each player last right-clicked a reward chest (a lockbox touches it), by game tick. */
public final class RewardClicks {
    private final Map<UUID, Long> ticks = new HashMap<>();

    /** A right-click on a block: {@code reward} when it's a reward chest. Any other click forgets the last one. */
    public void clicked(UUID player, long tick, boolean reward) {
        if (reward) ticks.put(player, tick);
        else ticks.remove(player);
    }

    /** Whether the player clicked a reward chest this very tick (opening it, or Quick Loot emptying it). */
    public boolean fresh(UUID player, long tick) {
        Long t = ticks.get(player);
        return t != null && t == tick;
    }

    public void clear() { ticks.clear(); }
}
