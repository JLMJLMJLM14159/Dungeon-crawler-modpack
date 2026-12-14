package com.baseshop;

import com.baseshop.core.Account;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** Every player's balance and recent sales, saved with the world. */
public final class ShopData extends SavedData {
    private final Map<UUID, Account<ItemStack>> accounts = new HashMap<>();

    public static ShopData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ShopData::load, ShopData::new, BaseShop.MODID);
    }

    public Account<ItemStack> account(UUID id) {
        return accounts.computeIfAbsent(id, k -> new Account<>());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag players = new ListTag();
        accounts.forEach((id, a) -> {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", id);
            t.putLong("balance", a.balance());
            t.putLong("nextId", a.nextId());
            ListTag sales = new ListTag();
            for (Account.Sale<ItemStack> s : a.sales()) {
                CompoundTag st = new CompoundTag();
                st.putLong("id", s.id());
                st.putLong("cents", s.cents());
                st.put("stack", s.stack().save(new CompoundTag()));
                sales.add(st);
            }
            t.put("sales", sales);
            players.add(t);
        });
        tag.put("players", players);
        return tag;
    }

    static ShopData load(CompoundTag tag) {
        ShopData d = new ShopData();
        for (Tag pt : tag.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) pt;
            List<Account.Sale<ItemStack>> sales = new ArrayList<>();
            for (Tag st : t.getList("sales", Tag.TAG_COMPOUND)) {
                CompoundTag s = (CompoundTag) st;
                ItemStack stack = ItemStack.of(s.getCompound("stack"));
                if (!stack.isEmpty()) sales.add(new Account.Sale<>(s.getLong("id"), stack, s.getLong("cents")));
            }
            d.accounts.put(t.getUUID("id"), new Account<>(t.getLong("balance"), t.getLong("nextId"), sales));
        }
        return d;
    }
}
