package com.baseshop.net;

import com.baseshop.BaseShop;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

/** The shop's messages: three clicks from the screen, and the shop's state back to it. */
public final class ShopNet {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BaseShop.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private ShopNet() {}

    public static void register() {
        CHANNEL.registerMessage(0, BuyPacket.class, BuyPacket::write, BuyPacket::read, BuyPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, SellPacket.class, SellPacket::write, SellPacket::read, SellPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, UndoPacket.class, UndoPacket::write, UndoPacket::read, UndoPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, ShopStatePacket.class, ShopStatePacket::write, ShopStatePacket::read,
                ShopStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void send(ServerPlayer p, ShopStatePacket msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), msg);
    }
}
