package com.deeppockets.net;

import com.deeppockets.Runs;
import com.deeppockets.Storage;
import com.deeppockets.core.Routes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: shift-click on a chest's (or other block's) slot puts that stack straight into storage. */
public record StorePacket(int containerId, int slot) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(slot);
    }

    public static StorePacket decode(FriendlyByteBuf buf) {
        return new StorePacket(buf.readVarInt(), buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (p == null || p.isSpectator()) return;
            AbstractContainerMenu menu = p.containerMenu;
            if (menu.containerId != containerId || slot < 0 || slot >= menu.slots.size()) return;
            Slot s = menu.slots.get(slot);
            if (s.container == p.getInventory() || !s.hasItem() || !s.mayPickup(p)) return;
            ItemStack taken = s.safeTake(s.getItem().getCount(), Integer.MAX_VALUE, p);
            Storage.store(p, taken, Routes.fromContainer(Runs.inRun(p), com.deeppockets.Events.isRewardMenu(p, menu),
                    com.deeppockets.Marks.isMarked(taken)));
            menu.broadcastChanges();
        });
        ctx.get().setPacketHandled(true);
    }
}
