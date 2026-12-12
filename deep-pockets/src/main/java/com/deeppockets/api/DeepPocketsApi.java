package com.deeppockets.api;

import com.deeppockets.PocketsData;
import com.deeppockets.Storage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * For other mods: read and spend what's in a player's Safe storage (never Temporary, which can't be used yet).
 * Server side only. Stable from Deep Pockets 1.2.0.
 */
public final class DeepPocketsApi {
    private DeepPocketsApi() {}

    /** How many matching items the player has in Safe storage. */
    public static long countSafe(ServerPlayer p, Predicate<ItemStack> match) {
        return PocketsData.of(p).safe.count(match);
    }

    /** Takes up to {@code n} matching items out of Safe storage (they're gone, not handed over). Returns how many. */
    public static long takeSafe(ServerPlayer p, Predicate<ItemStack> match, long n) {
        long taken = PocketsData.of(p).safe.takeMatching(match, n);
        if (taken > 0) Storage.changed(p);
        return taken;
    }
}
