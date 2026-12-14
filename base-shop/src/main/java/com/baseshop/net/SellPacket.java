package com.baseshop.net;

import com.baseshop.ShopActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Sell one, or a stack ({@code all}), of what the screen showed in a slot ({@code source} 0) or in Safe (1). */
public record SellPacket(int source, int slot, ItemStack expected, boolean all) {
    public static final int INVENTORY = 0, SAFE = 1;

    void write(FriendlyByteBuf buf) {
        buf.writeVarInt(source);
        buf.writeVarInt(slot);
        buf.writeItem(expected);
        buf.writeBoolean(all);
    }

    static SellPacket read(FriendlyByteBuf buf) {
        return new SellPacket(buf.readVarInt(), buf.readVarInt(), buf.readItem(), buf.readBoolean());
    }

    void handle(Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) ctx.get().enqueueWork(() -> ShopActions.sell(p, source, slot, expected, all));
        ctx.get().setPacketHandled(true);
    }
}
