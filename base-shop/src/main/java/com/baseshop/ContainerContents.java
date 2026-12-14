package com.baseshop;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Whether an item carries other items (a filled shulker box, a bundle, a container picked up with its contents).
 * The shop prices the item itself only, so these are refused rather than sold for the price of an empty one.
 */
public final class ContainerContents {
    private ContainerContents() {}

    public static boolean has(CompoundTag tag) {
        if (tag == null) return false;
        if (!tag.getList("Items", Tag.TAG_COMPOUND).isEmpty()) return true;
        CompoundTag be = tag.getCompound("BlockEntityTag");
        return !be.getList("Items", Tag.TAG_COMPOUND).isEmpty();
    }
}
