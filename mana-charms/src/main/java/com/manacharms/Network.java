package com.manacharms;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

public final class Network {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ManaCharms.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Network() {}

    static void register() {
        CHANNEL.registerMessage(0, DashPacket.class, DashPacket::write, DashPacket::read, DashPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, AbilityPacket.class, AbilityPacket::write, AbilityPacket::read, AbilityPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** Client to server: a charm key was pressed (one of the {@link Abilities} constants). */
    public record AbilityPacket(int ability) {
        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(ability);
        }

        static AbilityPacket read(FriendlyByteBuf buf) {
            return new AbilityPacket(buf.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player != null) Abilities.use(player, ability);
            });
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
}
