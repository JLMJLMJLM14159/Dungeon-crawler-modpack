package com.endlessgeneration;

import net.minecraft.nbt.CompoundTag;

/**
 * Mobs that give no extra rewards: ones from a mob spawner, and challenge-wave mobs (the challenge chest is their
 * reward, and a challenge can be restarted). Loot tables and other mods check {@code endlessgeneration_spawner} in the
 * mob's Forge data.
 */
public final class MobFlags {
    private MobFlags() {}

    public static void markNoReward(CompoundTag persistentData) {
        persistentData.putBoolean(EndlessGeneration.MOB_SPAWNER, true);
    }

    public static boolean isNoReward(CompoundTag persistentData) {
        return persistentData.getBoolean(EndlessGeneration.MOB_SPAWNER);
    }
}
