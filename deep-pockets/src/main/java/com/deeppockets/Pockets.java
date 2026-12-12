package com.deeppockets;

import com.deeppockets.core.Routes.Section;
import com.deeppockets.core.StackList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** One player's storage: Safe and Temporary. */
public final class Pockets {
    public static final StackList.Rules<ItemStack> RULES = new StackList.Rules<>() {
        @Override
        public boolean same(ItemStack a, ItemStack b) {
            return ItemStack.isSameItemSameTags(a, b);
        }

        @Override
        public boolean stackable(ItemStack k) {
            return !k.isDamageableItem();   // durability: each one wears differently
        }
    };

    public final StackList<ItemStack> safe = new StackList<>(RULES);
    public final StackList<ItemStack> temp = new StackList<>(RULES);

    public StackList<ItemStack> get(Section s) {
        return s == Section.TEMP ? temp : safe;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.put("safe", saveList(safe));
        t.put("temp", saveList(temp));
        return t;
    }

    public static Pockets load(CompoundTag t) {
        Pockets p = new Pockets();
        loadList(t.getList("safe", Tag.TAG_COMPOUND), p.safe);
        loadList(t.getList("temp", Tag.TAG_COMPOUND), p.temp);
        return p;
    }

    private static ListTag saveList(StackList<ItemStack> list) {
        ListTag out = new ListTag();
        for (StackList.Entry<ItemStack> e : list.entries()) {
            CompoundTag c = new CompoundTag();
            c.put("item", e.key().save(new CompoundTag()));   // one of it; the count is kept apart (no 127 limit)
            c.putLong("n", e.count());
            out.add(c);
        }
        return out;
    }

    private static void loadList(ListTag tags, StackList<ItemStack> into) {
        for (Tag t : tags) {
            CompoundTag c = (CompoundTag) t;
            ItemStack key = ItemStack.of(c.getCompound("item"));
            if (!key.isEmpty()) into.add(key, c.getLong("n"));   // items from removed mods are dropped
        }
    }
}
