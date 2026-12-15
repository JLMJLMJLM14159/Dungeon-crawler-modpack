package com.deeppockets;

import net.minecraft.advancements.CriteriaTriggers;
import com.deeppockets.core.Routes;
import com.deeppockets.core.Routes.Section;
import com.deeppockets.core.StackList;
import com.deeppockets.net.Net;
import com.deeppockets.net.SyncPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Server side: putting items into storage, taking them out, and what happens at the end of a floor or a run. */
public final class Storage {
    /** The 27 main inventory slots. They're hidden; anything that lands there goes into storage. */
    public static final int MAIN_FIRST = 9, MAIN_LAST = 35;

    private static final Set<UUID> DIRTY = new HashSet<>();

    private Storage() {}

    public static void changed(ServerPlayer p) {
        Pockets pk = PocketsData.of(p);
        com.deeppockets.core.SortOrder.Settings sort = Config.sort();
        if (sort.sorts()) {
            java.util.Comparator<com.deeppockets.core.StackList.Entry<ItemStack>> order = (a, b) -> sort.compare(
                    ItemGroups.of(a.key()), a.key().getHoverName().getString(), a.key().getDamageValue(), a.count(),
                    ItemGroups.of(b.key()), b.key().getHoverName().getString(), b.key().getDamageValue(), b.count());
            pk.safe.sort(order);
            pk.temp.sort(order);
        }
        PocketsData.get(p.getServer()).setDirty();
        DIRTY.add(p.getUUID());
    }

    /** Sends changed storage to its owners (once a tick). */
    public static void flush(MinecraftServer server) {
        if (DIRTY.isEmpty()) return;
        for (UUID id : DIRTY) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), SyncPacket.of(p));
        }
        DIRTY.clear();
    }

    public static void store(ServerPlayer p, ItemStack s, Section section) {
        if (s.isEmpty()) return;
        ItemStack got = s.copy();
        PocketsData.of(p).get(section).add(Marks.key(s), s.getCount());
        s.setCount(0);
        changed(p);
        // Vanilla grants "get this item" advancements (Who is Cutting Onions?, Diamonds!...) and unlocks recipes when an
        // item lands in the inventory. Storage is outside the inventory, so it says so itself.
        CriteriaTriggers.INVENTORY_CHANGED.trigger(p, p.getInventory(), got);
    }

    /** Picked up, looted or given. Tops up matching stacks on the hotbar first, like vanilla; the rest is stored. */
    public static void pickup(ServerPlayer p, ItemStack s) {
        if (SafeEntities.PICKING_SAFE.get()) {   // an owned (Safe) drop or projectile: Safe, whoever picks it up
            Marks.unmark(s);
            Inventory inv = p.getInventory();
            topUp(inv.getSelected(), s);
            topUp(inv.offhand.get(0), s);
            for (int i = 0; i < 9 && !s.isEmpty(); i++) topUp(inv.items.get(i), s);
            store(p, s, Section.SAFE);
            return;
        }
        boolean run = Runs.inRun(p);
        if (run && Events.fromReward(p)) {   // Quick Loot on a reward chest: what it gives stays what it was
            putAway(p, s);
            return;
        }
        if (run) Marks.mark(s);   // so it only joins stacks that are temporary too
        else Marks.unmark(s);
        Inventory inv = p.getInventory();
        topUp(inv.getSelected(), s);
        topUp(inv.offhand.get(0), s);
        for (int i = 0; i < 9 && !s.isEmpty(); i++) topUp(inv.items.get(i), s);
        store(p, s, Routes.pickup(run));
    }

    private static void topUp(ItemStack target, ItemStack s) {
        if (s.isEmpty() || target.isEmpty() || !ItemStack.isSameItemSameTags(target, s)) return;
        int n = Math.min(s.getCount(), target.getMaxStackSize() - target.getCount());
        if (n <= 0) return;
        target.grow(n);
        target.setPopTime(5);
        s.shrink(n);
    }

    /** Moved into the player's inventory out of a menu: tops up matching hotbar stacks, the rest is put away. */
    public static void receive(ServerPlayer p, ItemStack s) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < 9 && !s.isEmpty(); i++) topUp(inv.items.get(i), s);
        putAway(p, s);
    }

    /** Put away by the player: stays Safe, or Temporary if it was. */
    public static void putAway(ServerPlayer p, ItemStack s) {
        store(p, s, Routes.putAway(Runs.inRun(p), Marks.isMarked(s)));
    }

    /**
     * Anything in the hidden main slots goes into storage, and so does any temporary item that got onto the hotbar,
     * armour, offhand or cursor (a number key on a chest slot, another mod): temporary items can't be held.
     */
    public static void sweep(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = MAIN_FIRST; i <= MAIN_LAST; i++) {
            ItemStack s = inv.items.get(i);
            if (s.isEmpty()) continue;
            inv.items.set(i, ItemStack.EMPTY);
            putAway(p, s);
        }
        for (List<ItemStack> held : List.of(inv.items.subList(0, MAIN_FIRST), inv.armor, inv.offhand)) {
            for (int i = 0; i < held.size(); i++) {
                ItemStack s = held.get(i);
                if (s.isEmpty() || Routes.canHold(Marks.isMarked(s))) continue;
                held.set(i, ItemStack.EMPTY);
                putAway(p, s);
            }
        }
        AbstractContainerMenu menu = p.containerMenu;
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty() && !Routes.canHold(Marks.isMarked(carried))) {
            menu.setCarried(ItemStack.EMPTY);
            putAway(p, carried);
            menu.broadcastChanges();
        }
    }

    /** Index of the entry holding {@code expect}: {@code index} if it still does, otherwise searched. -1 if gone. */
    public static int find(StackList<ItemStack> list, int index, ItemStack expect) {
        List<StackList.Entry<ItemStack>> es = list.entries();
        if (index >= 0 && index < es.size() && ItemStack.isSameItemSameTags(es.get(index).key(), expect)) return index;
        for (int i = 0; i < es.size(); i++) if (ItemStack.isSameItemSameTags(es.get(i).key(), expect)) return i;
        return -1;
    }

    /** Takes up to {@code n} out of an entry. Temporary items can't be taken out (they stay until they're safe). */
    public static ItemStack takeOut(ServerPlayer p, Section section, int index, long n) {
        if (!Routes.canTakeOut(section)) return ItemStack.EMPTY;
        StackList<ItemStack> list = PocketsData.of(p).get(section);
        if (index < 0 || index >= list.entries().size()) return ItemStack.EMPTY;
        ItemStack key = list.entries().get(index).key();
        long got = list.take(index, n);
        if (got <= 0) return ItemStack.EMPTY;
        ItemStack out = key.copyWithCount((int) got);
        changed(p);
        return out;
    }

    /**
     * Shift-click in storage: a stack goes where shift-clicking it in the inventory would send it (into the open
     * chest or workbench, or onto the hotbar), through the open menu's own shift-click. What doesn't fit comes back.
     */
    public static void quickMove(ServerPlayer p, Section section, int index) {
        StackList<ItemStack> list = PocketsData.of(p).get(section);
        if (index < 0 || index >= list.entries().size()) return;
        ItemStack key = list.entries().get(index).key();
        AbstractContainerMenu menu = p.containerMenu;
        Inventory inv = p.getInventory();
        Slot slot = null;
        for (Slot s : menu.slots) {
            if (s.container == inv && s.getContainerSlot() >= MAIN_FIRST && s.getContainerSlot() <= MAIN_LAST && !s.hasItem()) {
                slot = s;
                break;
            }
        }
        if (slot == null) return;
        ItemStack stack = takeOut(p, section, index, key.getMaxStackSize());
        inv.items.set(slot.getContainerSlot(), stack);
        ItemStack moved;
        int guard = 0;
        do {
            moved = menu.quickMoveStack(p, slot.index);
        } while (!moved.isEmpty() && ItemStack.isSameItem(slot.getItem(), moved) && ++guard < 64);
        ItemStack left = inv.items.get(slot.getContainerSlot());
        inv.items.set(slot.getContainerSlot(), ItemStack.EMPTY);
        putAway(p, left);
        menu.broadcastChanges();
    }

    /**
     * Before the recipe book fills a crafting grid: ingredients for the recipe are taken out of storage into the hidden
     * main slots (Safe ones only: temporary items can't be used until they're safe). Up to a stack per ingredient when filling the grid ("all").
     */
    public static void stage(ServerPlayer p, List<net.minecraft.world.item.crafting.Ingredient> ingredients, boolean all) {
        Inventory inv = p.getInventory();
        Pockets pk = PocketsData.of(p);
        Section[] order = {Section.SAFE};   // temporary items can't be used until they're safe
        java.util.LinkedHashMap<ItemStack, long[]> wanted = new java.util.LinkedHashMap<>();   // key -> {section, amount}
        for (net.minecraft.world.item.crafting.Ingredient ing : ingredients) {
            if (ing.isEmpty()) continue;
            found:
            for (Section sec : order) {
                for (StackList.Entry<ItemStack> e : pk.get(sec).entries()) {
                    if (!ing.test(e.key())) continue;
                    ItemStack k = null;
                    for (ItemStack w : wanted.keySet()) if (ItemStack.isSameItemSameTags(w, e.key())) k = w;
                    if (k == null) wanted.put(k = e.key(), new long[]{sec.ordinal(), 0});
                    wanted.get(k)[1] += all ? e.key().getMaxStackSize() : 1;
                    break found;
                }
            }
        }
        int slot = MAIN_FIRST;
        for (var w : wanted.entrySet()) {
            Section sec = Section.values()[(int) w.getValue()[0]];
            long need = w.getValue()[1];
            while (need > 0) {
                while (slot <= MAIN_LAST && !inv.items.get(slot).isEmpty()) slot++;
                if (slot > MAIN_LAST) return;
                int i = find(pk.get(sec), -1, w.getKey());
                if (i < 0) break;
                ItemStack out = takeOut(p, sec, i, Math.min(need, w.getKey().getMaxStackSize()));
                if (out.isEmpty()) break;
                need -= out.getCount();
                inv.items.set(slot, out);
            }
        }
    }

    /** Went down a floor: Temporary becomes Safe and every mark goes. */
    public static void promote(ServerPlayer p) {
        Pockets pk = PocketsData.of(p);
        pk.safe.addAll(pk.temp);
        forEachHeld(p, (list, i) -> Marks.unmark(list.get(i)));
        changed(p);
    }

    /**
     * Died or gave up: half of what was in Temporary (rounded up) moves into Safe, and tools and armour move over with
     * half the durability they had left. Marked items kept anywhere else (ender chest, cursor) are halved the same way.
     */
    public static void wipe(ServerPlayer p) {
        Pockets pk = PocketsData.of(p);
        for (StackList.Entry<ItemStack> e : pk.temp.entries()) salvage(pk, e.key(), e.count());
        pk.temp.clear();
        forEachHeld(p, (list, i) -> {
            ItemStack s = list.get(i);
            if (!Marks.isMarked(s)) return;
            list.set(i, ItemStack.EMPTY);
            salvage(pk, Marks.key(s), s.getCount());
        });
        p.containerMenu.broadcastChanges();
        changed(p);
    }

    private static void salvage(Pockets pk, ItemStack key, long count) {
        ItemStack k = key.copy();
        if (k.isDamageableItem()) {
            k.setDamageValue(com.deeppockets.core.Salvage.damage(k.getMaxDamage(), k.getDamageValue()));
            pk.safe.add(k, count);   // each one is kept, worn down
        } else {
            pk.safe.add(k, com.deeppockets.core.Salvage.count(count));
        }
    }

    public static void removeMarked(net.minecraft.world.entity.player.Player p) {
        forEachHeld(p, (list, i) -> {
            if (Marks.isMarked(list.get(i))) list.set(i, ItemStack.EMPTY);
        });
        if (Marks.isMarked(p.containerMenu.getCarried())) p.containerMenu.setCarried(ItemStack.EMPTY);
        p.containerMenu.broadcastChanges();
    }

    /** Every list of items the player keeps on them: inventory, armor, offhand and ender chest. */
    private static void forEachHeld(net.minecraft.world.entity.player.Player p, java.util.function.ObjIntConsumer<java.util.List<ItemStack>> f) {
        Inventory inv = p.getInventory();
        for (List<ItemStack> list : List.of(inv.items, inv.armor, inv.offhand))
            for (int i = 0; i < list.size(); i++) f.accept(list, i);
        var ender = p.getEnderChestInventory();
        List<ItemStack> view = new java.util.AbstractList<>() {
            public ItemStack get(int i) { return ender.getItem(i); }
            public ItemStack set(int i, ItemStack s) { ItemStack old = ender.getItem(i); ender.setItem(i, s); return old; }
            public int size() { return ender.getContainerSize(); }
        };
        for (int i = 0; i < view.size(); i++) f.accept(view, i);
        ItemStack carried = p.containerMenu.getCarried();
        if (!carried.isEmpty()) f.accept(new java.util.AbstractList<>() {
            public ItemStack get(int i) { return p.containerMenu.getCarried(); }
            public ItemStack set(int i, ItemStack s) { ItemStack old = p.containerMenu.getCarried(); p.containerMenu.setCarried(s); return old; }
            public int size() { return 1; }
        }, 0);
    }
}
