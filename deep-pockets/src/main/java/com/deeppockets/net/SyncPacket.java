package com.deeppockets.net;

import com.deeppockets.ClientPockets;
import com.deeppockets.Pockets;
import com.deeppockets.PocketsData;
import com.deeppockets.Runs;
import com.deeppockets.core.StackList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server to client: the player's whole storage. */
public record SyncPacket(List<ClientPockets.Entry> safe, List<ClientPockets.Entry> temp, boolean inRun) {
    public static SyncPacket of(ServerPlayer p) {
        Pockets pk = PocketsData.of(p);
        return new SyncPacket(view(pk.safe), view(pk.temp), Runs.inRun(p));
    }

    private static List<ClientPockets.Entry> view(StackList<ItemStack> list) {
        List<ClientPockets.Entry> out = new ArrayList<>();
        for (StackList.Entry<ItemStack> e : list.entries()) out.add(new ClientPockets.Entry(e.key(), e.count()));
        return out;
    }

    public void encode(FriendlyByteBuf buf) {
        write(buf, safe);
        write(buf, temp);
        buf.writeBoolean(inRun);
    }

    private static void write(FriendlyByteBuf buf, List<ClientPockets.Entry> list) {
        buf.writeVarInt(list.size());
        for (ClientPockets.Entry e : list) {
            buf.writeItem(e.key());
            buf.writeVarLong(e.count());
        }
    }

    public static SyncPacket decode(FriendlyByteBuf buf) {
        return new SyncPacket(read(buf), read(buf), buf.readBoolean());
    }

    private static List<ClientPockets.Entry> read(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<ClientPockets.Entry> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(new ClientPockets.Entry(buf.readItem(), buf.readVarLong()));
        return out;
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientPockets.safe = safe;
            ClientPockets.temp = temp;
            ClientPockets.inRun = inRun;
        });
        ctx.get().setPacketHandled(true);
    }
}
