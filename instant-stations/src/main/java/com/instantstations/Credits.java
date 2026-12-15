package com.instantstations;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.UUID;

/** Each player's leftover fuel, kept in the block entity's Forge persistent data as uuid → ticks (or brews). */
public final class Credits {
    private Credits() {}

    public static final String KEY = "instantstations:credit";

    /** The credit used by hoppers (the block's own slots), separate from every player's. */
    public static final UUID HOPPER = new UUID(0L, 0L);

    public static int get(CompoundTag data, UUID player) {
        return data.getCompound(KEY).getInt(player.toString());
    }

    public static void set(CompoundTag data, UUID player, int credit) {
        CompoundTag map = data.getCompound(KEY);
        if (credit > 0) map.putInt(player.toString(), credit);
        else map.remove(player.toString());
        if (map.isEmpty()) data.remove(KEY);
        else data.put(KEY, map);
    }

    public static boolean any(CompoundTag data) {
        return !data.getCompound(KEY).isEmpty();
    }

    public static int get(BlockEntity be, UUID player) { return get(be.getPersistentData(), player); }

    public static void set(BlockEntity be, UUID player, int credit) {
        set(be.getPersistentData(), player, credit);
        be.setChanged();
    }

    public static boolean any(BlockEntity be) { return any(be.getPersistentData()); }
}
