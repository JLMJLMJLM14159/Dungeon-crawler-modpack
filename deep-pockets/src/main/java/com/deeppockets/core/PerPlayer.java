package com.deeppockets.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** One copy of something for each player (the safe chest's loot), made the first time that player asks for it. */
public final class PerPlayer<T> {
    private final Map<UUID, T> copies = new LinkedHashMap<>();

    public T get(UUID player, Supplier<T> make) { return copies.computeIfAbsent(player, u -> make.get()); }

    public boolean has(UUID player) { return copies.containsKey(player); }

    public void put(UUID player, T copy) { copies.put(player, copy); }

    public Map<UUID, T> all() { return copies; }

    /** The loot seed for one player: the chest's seed mixed with theirs, so each player rolls their own loot. */
    public static long seedFor(long seed, UUID player) {
        long h = seed * 0x9E3779B97F4A7C15L ^ player.getMostSignificantBits();
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L ^ player.getLeastSignificantBits();
        return h ^ (h >>> 29);
    }
}
