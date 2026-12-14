package com.baseshop;

import com.baseshop.core.Account;
import com.baseshop.core.Money;
import com.baseshop.core.SellCheck;
import com.baseshop.net.SellPacket;
import com.baseshop.net.ShopNet;
import com.baseshop.net.ShopStatePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;

import java.util.*;

/** What the shop does when a player clicks. Every action re-checks that they're at a counter at the base. */
public final class ShopActions {
    private static final boolean DP = ModList.get().isLoaded("deeppockets");
    private static final double REACH_SQ = 8 * 8;
    private static final Map<UUID, BlockPos> AT = new HashMap<>();

    private ShopActions() {}

    static void open(ServerPlayer p, BlockPos pos) {
        AT.put(p.getUUID(), pos.immutable());
        send(p, true, null);
    }

    private static boolean atCounter(ServerPlayer p) {
        BlockPos pos = AT.get(p.getUUID());
        if (pos == null || !p.level().getBlockState(pos).is(BaseShop.SHOP_COUNTER.get())) return false;
        if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > REACH_SQ) return false;
        return Access.canOpen(p);
    }

    private static Account<ItemStack> account(ServerPlayer p) {
        return ShopData.get(p.getServer()).account(p.getUUID());
    }

    private static void changed(ServerPlayer p) {
        ShopData.get(p.getServer()).setDirty();
    }

    public static void buy(ServerPlayer p, String id, boolean stack) {
        if (!atCounter(p)) return;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Item item = rl == null ? Items.AIR : BuiltInRegistries.ITEM.get(rl);
        Double price = Prices.current().prices().get(id);
        if (item == Items.AIR || price == null || !Prices.forSale(id)) {
            send(p, false, Component.translatable("baseshop.not_for_sale"));
            return;
        }
        int n = stack ? new ItemStack(item).getMaxStackSize() : 1;
        long cost = Money.buyCents(price) * n;
        if (!account(p).spend(cost)) {
            send(p, false, Component.translatable("baseshop.too_poor", Money.format(cost)));
            return;
        }
        changed(p);
        ItemStack bought = new ItemStack(item, n);
        Component name = bought.getHoverName();
        give(p, bought);
        send(p, false, Component.translatable("baseshop.bought", n, name, Money.format(cost)));
    }

    public static void sell(ServerPlayer p, int source, int slot, ItemStack expected, boolean all) {
        if (!atCounter(p)) return;
        if (source == SellPacket.INVENTORY) sellFromInventory(p, slot, expected, all);
        else if (source == SellPacket.SAFE && DP) sellFromSafe(p, expected, all);
    }

    private static void sellFromInventory(ServerPlayer p, int slot, ItemStack expected, boolean all) {
        Inventory inv = p.getInventory();
        if (slot < 0 || slot >= inv.getContainerSize()) return;
        ItemStack inSlot = inv.getItem(slot);
        int n = all ? inSlot.getCount() : 1;
        if (!SellCheck.stillThere(inSlot.isEmpty() ? null : inSlot, inSlot.getCount(), expected, n, ItemStack::isSameItemSameTags)) {
            send(p, false, Component.translatable("baseshop.moved"));
            return;
        }
        if (full(p, inSlot)) return;
        long each = ItemPricer.saleCentsEach(inSlot);
        if (!priced(p, each)) return;
        ItemStack sold = inSlot.split(n);
        inv.setChanged();
        record(p, sold, each);
    }

    private static void sellFromSafe(ServerPlayer p, ItemStack expected, boolean all) {
        ItemStack found = null;
        long count = 0;
        for (var e : DpBridge.safe(p))
            if (ItemStack.isSameItemSameTags(e.stack(), expected)) { found = e.stack(); count = e.count(); break; }
        int n = all ? (int) Math.min(count, expected.getMaxStackSize()) : 1;
        if (!SellCheck.stillThere(found, (int) Math.min(count, Integer.MAX_VALUE), expected, n, ItemStack::isSameItemSameTags)) {
            send(p, false, Component.translatable("baseshop.moved"));
            return;
        }
        if (full(p, found)) return;
        long each = ItemPricer.saleCentsEach(found);
        if (!priced(p, each)) return;
        long taken = DpBridge.take(p, found, n);
        if (taken <= 0) {
            send(p, false, Component.translatable("baseshop.moved"));
            return;
        }
        record(p, found.copyWithCount((int) taken), each);
    }

    /** What the Sell tab shows per item: the sale price, -1 for no price, {@link ShopStatePacket#FULL} for a container with items in it. */
    private static long shownCents(ItemStack s) {
        return ContainerContents.has(s.getTag()) ? ShopStatePacket.FULL : ItemPricer.saleCentsEach(s);
    }

    private static boolean full(ServerPlayer p, ItemStack s) {
        if (!ContainerContents.has(s.getTag())) return false;
        send(p, false, Component.translatable("baseshop.not_empty"));
        return true;
    }

    private static boolean priced(ServerPlayer p, long each) {
        if (each < 0) { send(p, false, Component.translatable("baseshop.no_price")); return false; }
        if (each == 0) { send(p, false, Component.translatable("baseshop.worthless")); return false; }
        return true;
    }

    private static void record(ServerPlayer p, ItemStack sold, long each) {
        long cents = each * sold.getCount();
        account(p).recordSale(sold.copy(), cents);
        changed(p);
        send(p, false, Component.translatable("baseshop.sold", sold.getCount(), sold.getHoverName(), Money.format(cents)));
    }

    public static void undo(ServerPlayer p, long id) {
        if (!atCounter(p)) return;
        Account<ItemStack> a = account(p);
        long cents = 0;
        for (Account.Sale<ItemStack> s : a.sales()) if (s.id() == id) cents = s.cents();
        Account.UndoResult<ItemStack> r = a.undo(id);
        switch (r.status()) {
            case OK -> {
                changed(p);
                ItemStack back = r.stack().copy();
                Component name = back.getHoverName();
                int n = back.getCount();
                give(p, back);
                send(p, false, Component.translatable("baseshop.undone", n, name, Money.format(cents)));
            }
            case TOO_POOR -> send(p, false, Component.translatable("baseshop.undo_too_poor", Money.format(cents)));
            case NOT_FOUND -> send(p, false, Component.translatable("baseshop.undo_gone"));
        }
    }

    /** Into Safe storage with Deep Pockets, else the inventory (dropped at their feet if it's full). */
    private static void give(ServerPlayer p, ItemStack s) {
        if (DP) { DpBridge.give(p, s); return; }
        if (!p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
    }

    static void send(ServerPlayer p, boolean open, Component message) {
        List<ShopStatePacket.BuyEntry> buy = new ArrayList<>();
        Prices.current().prices().forEach((id, price) -> {
            if (Prices.forSale(id)) buy.add(new ShopStatePacket.BuyEntry(id, Money.buyCents(price)));
        });
        List<ShopStatePacket.SellEntry> sell = new ArrayList<>();
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty())
                sell.add(new ShopStatePacket.SellEntry(SellPacket.INVENTORY, i, s.copyWithCount(1), s.getCount(), shownCents(s)));
        }
        if (DP)
            for (var e : DpBridge.safe(p))
                sell.add(new ShopStatePacket.SellEntry(SellPacket.SAFE, -1, e.stack(), (int) Math.min(e.count(), Integer.MAX_VALUE),
                        shownCents(e.stack())));
        List<ShopStatePacket.SaleEntry> sales = new ArrayList<>();
        Account<ItemStack> a = account(p);
        for (Account.Sale<ItemStack> s : a.sales()) sales.add(new ShopStatePacket.SaleEntry(s.id(), s.stack(), s.cents()));
        ShopNet.send(p, new ShopStatePacket(open, a.balance(), message, buy, sell, sales));
    }
}
