package com.deeppockets.core;

import java.util.Objects;
import java.util.UUID;

/** Rules for items and projectiles in the world that still belong to a player's Safe. */
public final class OwnedDrops {
    private OwnedDrops() {}

    /** Two item entities may merge only if neither is owned, or both belong to the same player. */
    public static boolean canMerge(UUID ownerA, UUID ownerB) {
        return Objects.equals(ownerA, ownerB);
    }

    /** Picking up an owned item or projectile puts it in the picker's Safe. */
    public static boolean safePickup(UUID owner) {
        return owner != null;
    }
}
