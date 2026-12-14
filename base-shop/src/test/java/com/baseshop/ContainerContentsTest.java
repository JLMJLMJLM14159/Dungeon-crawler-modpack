package com.baseshop;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContainerContentsTest {
    private static ListTag oneItem() {
        CompoundTag diamond = new CompoundTag();
        diamond.putString("id", "minecraft:diamond");
        diamond.putByte("Count", (byte) 64);
        ListTag items = new ListTag();
        items.add(diamond);
        return items;
    }

    @Test
    void fullShulkerBoxHasContents() {
        CompoundTag be = new CompoundTag();
        be.put("Items", oneItem());
        CompoundTag tag = new CompoundTag();
        tag.put("BlockEntityTag", be);
        assertTrue(ContainerContents.has(tag));
    }

    @Test
    void fullBundleHasContents() {
        CompoundTag tag = new CompoundTag();
        tag.put("Items", oneItem());
        assertTrue(ContainerContents.has(tag));
    }

    @Test
    void emptyOrPlainItemsHaveNone() {
        assertFalse(ContainerContents.has(null));
        CompoundTag be = new CompoundTag();
        be.put("Items", new ListTag());
        CompoundTag tag = new CompoundTag();
        tag.put("BlockEntityTag", be);
        tag.putInt("Damage", 3);
        assertFalse(ContainerContents.has(tag));
    }
}
