package com.baseshop.net;

import com.baseshop.ShopActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Undo one of the recent sales. */
public record UndoPacket(long saleId) {
    void write(FriendlyByteBuf buf) { buf.writeVarLong(saleId); }

    static UndoPacket read(FriendlyByteBuf buf) { return new UndoPacket(buf.readVarLong()); }

    void handle(Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) ctx.get().enqueueWork(() -> ShopActions.undo(p, saleId));
        ctx.get().setPacketHandled(true);
    }
}
