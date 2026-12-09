package com.endlessgenerationmobinfo;

import com.endlessgeneration.EndlessGeneration;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/**
 * Endless Generation saves each dungeon mob's floor (and whether it's a boss) on the server only. When a player's
 * client starts seeing a dungeon mob, this sends that player those two values.
 */
public final class MobInfoSync {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EndlessGenerationMobInfo.MOD_ID, "info"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** One mob's info. entityId is the client-side entity id. */
    public record MobInfoPacket(int entityId, int floor, boolean boss) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
            buf.writeVarInt(floor);
            buf.writeBoolean(boss);
        }

        static MobInfoPacket decode(FriendlyByteBuf buf) {
            return new MobInfoPacket(buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.endlessgenerationmobinfo.client.ClientMobInfo.set(this));
            ctx.get().setPacketHandled(true);
        }
    }

    private MobInfoSync() {}

    static void register() {
        CHANNEL.messageBuilder(MobInfoPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MobInfoPacket::encode)
                .decoder(MobInfoPacket::decode)
                .consumerMainThread(MobInfoPacket::handle)
                .add();
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof LivingEntity mob) || !(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = mob.getPersistentData();
        if (!data.contains(EndlessGeneration.MOB_FLOOR)) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new MobInfoPacket(mob.getId(), data.getInt(EndlessGeneration.MOB_FLOOR), data.getBoolean(EndlessGeneration.MOB_BOSS)));
    }
}
