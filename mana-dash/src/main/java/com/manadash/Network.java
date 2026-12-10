package com.manadash;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

public final class Network {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ManaDash.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Network() {}

    static void register() {
        CHANNEL.registerMessage(0, ManaPacket.class, ManaPacket::write, ManaPacket::read, ManaPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, DashPacket.class, DashPacket::write, DashPacket::read, DashPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** Server to client: the player's mana and max mana, for the bar. */
    public record ManaPacket(float mana, float max) {
        void write(FriendlyByteBuf buf) {
            buf.writeFloat(mana);
            buf.writeFloat(max);
        }

        static ManaPacket read(FriendlyByteBuf buf) {
            return new ManaPacket(buf.readFloat(), buf.readFloat());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.manadash.client.ManaClient.set(mana, max)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Client to server: the Dash key was pressed, with the movement keys held at the time (-1..1 each). */
    public record DashPacket(float forward, float strafe) {
        void write(FriendlyByteBuf buf) {
            buf.writeFloat(forward);
            buf.writeFloat(strafe);
        }

        static DashPacket read(FriendlyByteBuf buf) {
            return new DashPacket(buf.readFloat(), buf.readFloat());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player != null) Dash.tryDash(player, forward, strafe);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    static void sendMana(ServerPlayer player, float mana, float max) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ManaPacket(mana, max));
    }
}
