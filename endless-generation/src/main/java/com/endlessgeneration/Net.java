package com.endlessgeneration;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Server to client messages. */
public final class Net {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EndlessGeneration.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Net() {}

    static void register() {
        CHANNEL.registerMessage(0, DownedPacket.class, DownedPacket::write, DownedPacket::read, DownedPacket::handle);
    }

    /** You're downed (crawl) or up again. */
    public record DownedPacket(boolean down) {
        void write(FriendlyByteBuf buf) { buf.writeBoolean(down); }

        static DownedPacket read(FriendlyByteBuf buf) { return new DownedPacket(buf.readBoolean()); }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.endlessgeneration.client.DownedClient.set(down)));
            ctx.get().setPacketHandled(true);
        }
    }
}
