package com.deeppockets.net;

import com.deeppockets.PocketsData;
import com.deeppockets.Storage;
import com.deeppockets.core.Routes.Section;
import com.deeppockets.core.StackList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: a click on the storage panel. {@code key} is the item clicked, to check the entry still is it. */
public record ClickPacket(Section section, int index, ItemStack key, Action action) {
    public enum Action { TAKE, TAKE_HALF, QUICK_MOVE, PUT_ALL, PUT_ONE }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(section);
        buf.writeVarInt(index);
        buf.writeItem(key);
        buf.writeEnum(action);
    }

    public static ClickPacket decode(FriendlyByteBuf buf) {
        return new ClickPacket(buf.readEnum(Section.class), buf.readVarInt(), buf.readItem(), buf.readEnum(Action.class));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (p == null || p.isSpectator()) return;
            AbstractContainerMenu menu = p.containerMenu;
            ItemStack carried = menu.getCarried();
            switch (action) {
                case PUT_ALL -> {
                    Storage.putAway(p, carried);
                    menu.setCarried(ItemStack.EMPTY);
                }
                case PUT_ONE -> {
                    if (!carried.isEmpty()) Storage.putAway(p, carried.split(1));
                }
                case TAKE, TAKE_HALF, QUICK_MOVE -> {
                    if (!com.deeppockets.core.Routes.canTakeOut(section)) return;   // temporary: look, don't touch
                    StackList<ItemStack> list = PocketsData.of(p).get(section);
                    int i = Storage.find(list, index, key);
                    if (i < 0) return;
                    if (action == Action.QUICK_MOVE) {
                        Storage.quickMove(p, section, i);
                        return;
                    }
                    if (!carried.isEmpty()) return;
                    long have = list.entries().get(i).count();
                    long n = Math.min(have, list.entries().get(i).key().getMaxStackSize());
                    if (action == Action.TAKE_HALF) n = (n + 1) / 2;
                    menu.setCarried(Storage.takeOut(p, section, i, n));
                }
            }
            menu.broadcastChanges();
        });
        ctx.get().setPacketHandled(true);
    }
}
