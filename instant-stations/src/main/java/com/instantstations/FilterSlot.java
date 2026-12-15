package com.instantstations;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** A slot that only takes what {@code accepts} allows, up to {@code max} items. */
final class FilterSlot extends Slot {
    private final Predicate<ItemStack> accepts;
    private final int max;

    FilterSlot(Container c, int index, int x, int y, Predicate<ItemStack> accepts, int max) {
        super(c, index, x, y);
        this.accepts = accepts;
        this.max = max;
    }

    @Override public boolean mayPlace(ItemStack s) { return accepts.test(s); }

    @Override public int getMaxStackSize() { return max; }
}
