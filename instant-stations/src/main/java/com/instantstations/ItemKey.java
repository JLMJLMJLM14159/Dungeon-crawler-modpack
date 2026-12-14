package com.instantstations;

import com.instantstations.core.Cook.Stack;
import net.minecraft.world.item.ItemStack;

/** One item (with its NBT, without Deep Pockets' Temporary mark) as a key for the core rules. */
public final class ItemKey {
    public static final String TEMP = "deeppockets_temporary";

    public final ItemStack proto;

    private ItemKey(ItemStack proto) { this.proto = proto; }

    public static ItemKey of(ItemStack s) {
        ItemStack k = s.copyWithCount(1);
        if (k.hasTag() && k.getTag().contains(TEMP)) {
            k.getTag().remove(TEMP);
            if (k.getTag().isEmpty()) k.setTag(null);
        }
        return new ItemKey(k);
    }

    public static boolean isTemp(ItemStack s) {
        return !s.isEmpty() && s.hasTag() && s.getTag().getBoolean(TEMP);
    }

    /** The stack as the core sees it, or null when empty. */
    public static Stack<ItemKey> toStack(ItemStack s) {
        return s.isEmpty() ? null : new Stack<>(of(s), s.getCount(), isTemp(s));
    }

    public static ItemStack toItem(Stack<ItemKey> s) {
        if (s == null) return ItemStack.EMPTY;
        ItemStack out = s.item().proto.copyWithCount(s.count());
        if (s.temp()) out.getOrCreateTag().putBoolean(TEMP, true);
        return out;
    }

    @Override public boolean equals(Object o) {
        return o instanceof ItemKey k && ItemStack.isSameItemSameTags(proto, k.proto);
    }

    @Override public int hashCode() { return proto.getItem().hashCode(); }
}
