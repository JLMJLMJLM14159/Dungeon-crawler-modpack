package com.baseshop.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Everything the shop screen shows. Sent when the shop opens ({@code open}) and after every click. */
public record ShopStatePacket(boolean open, long balance, Component message, List<BuyEntry> buy, List<SellEntry> sell,
                              List<SaleEntry> sales) {
    /** A Sell entry's centsEach for a container that still has items in it. */
    public static final long FULL = -2;

    /** An item for sale and what one costs. */
    public record BuyEntry(String item, long cents) {}

    /** Something the player could sell: {@code stack} is one of them, {@code count} how many; cents -1 = no price. */
    public record SellEntry(int source, int slot, ItemStack stack, int count, long centsEach) {}

    /** A recent sale that can be undone. */
    public record SaleEntry(long id, ItemStack stack, long cents) {}

    void write(FriendlyByteBuf buf) {
        buf.writeBoolean(open);
        buf.writeVarLong(balance);
        buf.writeBoolean(message != null);
        if (message != null) buf.writeComponent(message);
        buf.writeVarInt(buy.size());
        for (BuyEntry b : buy) { buf.writeUtf(b.item()); buf.writeVarLong(b.cents()); }
        buf.writeVarInt(sell.size());
        for (SellEntry s : sell) {
            buf.writeVarInt(s.source()); buf.writeVarInt(s.slot()); buf.writeItem(s.stack());
            buf.writeVarInt(s.count()); buf.writeLong(s.centsEach());
        }
        buf.writeVarInt(sales.size());
        for (SaleEntry s : sales) { buf.writeVarLong(s.id()); buf.writeItem(s.stack()); buf.writeVarLong(s.cents()); }
    }

    static ShopStatePacket read(FriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        long balance = buf.readVarLong();
        Component msg = buf.readBoolean() ? buf.readComponent() : null;
        int n = buf.readVarInt();
        List<BuyEntry> buy = new ArrayList<>(n);
        for (int i = 0; i < n; i++) buy.add(new BuyEntry(buf.readUtf(), buf.readVarLong()));
        n = buf.readVarInt();
        List<SellEntry> sell = new ArrayList<>(n);
        for (int i = 0; i < n; i++)
            sell.add(new SellEntry(buf.readVarInt(), buf.readVarInt(), buf.readItem(), buf.readVarInt(), buf.readLong()));
        n = buf.readVarInt();
        List<SaleEntry> sales = new ArrayList<>(n);
        for (int i = 0; i < n; i++) sales.add(new SaleEntry(buf.readVarLong(), buf.readItem(), buf.readVarLong()));
        return new ShopStatePacket(open, balance, msg, buy, sell, sales);
    }

    void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.baseshop.client.ShopScreen.receive(this)));
        ctx.get().setPacketHandled(true);
    }
}
