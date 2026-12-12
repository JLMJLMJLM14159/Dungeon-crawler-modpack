package com.brokenweaponicons;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * Lukas' Weapon Leveling swaps a weapon that breaks for a "weaponleveling:broken" item that keeps the weapon in its
 * NBT under "Item". These helpers find that weapon so it can be drawn instead of the empty broken item.
 */
public final class BrokenStacks {
    public static final String BROKEN_ID = "weaponleveling:broken";
    private static final String TAG_ITEM = "Item";

    private BrokenStacks() {}

    static boolean shouldUnwrap(String itemId, boolean holdsItem) {
        return BROKEN_ID.equals(itemId) && holdsItem;
    }

    public static boolean isBroken(ItemStack stack) {
        return !stack.isEmpty() && BROKEN_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    /** The weapon a broken item holds, or the stack itself if it isn't a broken item (or holds nothing usable). */
    public static ItemStack unwrap(ItemStack stack) {
        if (stack.isEmpty()) return stack;
        CompoundTag tag = stack.getTag();
        boolean holds = tag != null && tag.contains(TAG_ITEM, Tag.TAG_COMPOUND);
        if (!shouldUnwrap(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), holds)) return stack;
        ItemStack inside = ItemStack.of(tag.getCompound(TAG_ITEM));
        return inside.isEmpty() ? stack : inside;
    }
}
