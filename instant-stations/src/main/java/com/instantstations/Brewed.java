package com.instantstations;

import net.minecraft.nbt.CompoundTag;

/**
 * Which of a brewing stand's bottle slots hold a bottle this stand has brewed (kept in the block entity's Forge
 * persistent data). A hopper below only takes those, so it never pulls out a bottle before the ingredient arrives.
 */
public final class Brewed {
    private Brewed() {}

    public static final String KEY = "instantstations:brewed";

    public static boolean is(CompoundTag data, int slot) {
        return (data.getInt(KEY) & (1 << slot)) != 0;
    }

    public static void mark(CompoundTag data, int slot) {
        data.putInt(KEY, data.getInt(KEY) | (1 << slot));
    }

    public static void clear(CompoundTag data, int slot) {
        int bits = data.getInt(KEY) & ~(1 << slot);
        if (bits == 0) data.remove(KEY);
        else data.putInt(KEY, bits);
    }
}
