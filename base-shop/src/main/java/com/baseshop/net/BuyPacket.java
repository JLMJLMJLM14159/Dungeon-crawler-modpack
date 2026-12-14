package com.baseshop.net;

import com.baseshop.ShopActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Buy one, or a stack ({@code stack}), of an item. */
public record BuyPacket(String item, boolean stack) {
    void write(FriendlyByteBuf buf) {
        buf.writeUtf(item);
        buf.writeBoolean(stack);
    }

    static BuyPacket read(FriendlyByteBuf buf) {
        return new BuyPacket(buf.readUtf(), buf.readBoolean());
    }

    void handle(Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) ctx.get().enqueueWork(() -> ShopActions.buy(p, item, stack));
        ctx.get().setPacketHandled(true);
    }
}
