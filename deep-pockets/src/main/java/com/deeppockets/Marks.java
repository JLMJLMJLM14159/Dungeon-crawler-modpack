package com.deeppockets;

import net.minecraft.world.item.ItemStack;

/** The "Temporary" mark on items taken out of Temporary (or found during a run) that sit on the hotbar or in chests. */
public final class Marks {
    public static final String TAG = "deeppockets_temporary";

    private Marks() {}

    public static boolean isMarked(ItemStack s) {
        return !s.isEmpty() && s.hasTag() && s.getTag().getBoolean(TAG);
    }

    public static void mark(ItemStack s) {
        if (!s.isEmpty()) s.getOrCreateTag().putBoolean(TAG, true);
    }

    public static void unmark(ItemStack s) {
        if (s.hasTag() && s.getTag().contains(TAG)) {
            s.getTag().remove(TAG);
            if (s.getTag().isEmpty()) s.setTag(null);
        }
    }

    /** What storage keeps for an item: one of it, without the mark. */
    public static ItemStack key(ItemStack s) {
        ItemStack k = s.copyWithCount(1);
        unmark(k);
        return k;
    }
}
