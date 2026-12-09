package com.endlessgenerationmap;

import com.endlessgeneration.EndlessGeneration;
import com.endlessgeneration.RoomLibrary;
import com.endlessgeneration.Run;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Sends each player the part of their run's map they know about: every room they've been in, plus the rooms right
 * behind the open doors of those rooms (drawn as "not explored yet").
 */
public final class MapSync {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EndlessGenerationMap.MOD_ID, "map"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** A room on the map. type is the index in {@link RoomLibrary#TYPES}. */
    public record MapRoom(int minCellX, int minCellZ, int cellsX, int cellsZ, int type, int depth, boolean visited) {}

    /** An open door: from cell (cellX, cellZ) through its {@code facing} side. */
    public record MapDoor(int cellX, int cellZ, Direction facing) {}

    /** The whole map. An empty map (no rooms) means "not in a run". */
    public record MapPacket(int floor, List<MapRoom> rooms, List<MapDoor> doors) {
        static final MapPacket EMPTY = new MapPacket(0, List.of(), List.of());

        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(floor);
            buf.writeVarInt(rooms.size());
            for (MapRoom r : rooms) {
                buf.writeVarInt(r.minCellX);
                buf.writeVarInt(r.minCellZ);
                buf.writeVarInt(r.cellsX);
                buf.writeVarInt(r.cellsZ);
                buf.writeByte(r.type);
                buf.writeVarInt(r.depth);
                buf.writeBoolean(r.visited);
            }
            buf.writeVarInt(doors.size());
            for (MapDoor d : doors) {
                buf.writeVarInt(d.cellX);
                buf.writeVarInt(d.cellZ);
                buf.writeByte(d.facing.get2DDataValue());
            }
        }

        static MapPacket decode(FriendlyByteBuf buf) {
            int floor = buf.readVarInt();
            int n = buf.readVarInt();
            List<MapRoom> rooms = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                rooms.add(new MapRoom(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                        buf.readByte(), buf.readVarInt(), buf.readBoolean()));
            }
            int m = buf.readVarInt();
            List<MapDoor> doors = new ArrayList<>(m);
            for (int i = 0; i < m; i++) {
                doors.add(new MapDoor(buf.readVarInt(), buf.readVarInt(), Direction.from2DDataValue(buf.readByte())));
            }
            return new MapPacket(floor, rooms, doors);
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            // Only touch client classes on the client.
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.endlessgenerationmap.client.ClientMap.set(this));
            ctx.get().setPacketHandled(true);
        }
    }

    /** What was last sent to each player, so the map is only re-sent when it changes. */
    private static final Map<UUID, Long> LAST_SENT = new HashMap<>();

    private MapSync() {}

    public static void register() {
        CHANNEL.messageBuilder(MapPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MapPacket::encode)
                .decoder(MapPacket::decode)
                .consumerMainThread(MapPacket::handle)
                .add();
    }

    /** Sends the map if anything on it changed since last time (or always, if {@code force}). */
    public static void update(ServerPlayer player, Run run, boolean force) {
        long visited = run.rooms.stream().filter(r -> r.visited).count();
        long signature = run.seed * 31 + run.floor * 7_919L + run.rooms.size() * 100_003L + visited;
        Long last = LAST_SENT.get(player.getUUID());
        if (!force && last != null && last == signature) return;
        LAST_SENT.put(player.getUUID(), signature);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), build(run));
    }

    /** Clears the player's map (their run ended). */
    public static void clear(ServerPlayer player) {
        LAST_SENT.remove(player.getUUID());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), MapPacket.EMPTY);
    }

    /** Clears the player's map if they were sent one (their run has ended). */
    public static void clearIfSent(ServerPlayer player) {
        if (LAST_SENT.containsKey(player.getUUID())) clear(player);
    }

    public static void forget(UUID player) {
        LAST_SENT.remove(player);
    }

    static MapPacket build(Run run) {
        List<MapRoom> rooms = new ArrayList<>();
        List<MapDoor> doors = new ArrayList<>();
        java.util.Set<Run.PlacedRoom> shown = new java.util.HashSet<>();
        for (Run.PlacedRoom room : run.rooms) {
            if (!room.visited) continue;
            shown.add(room);
            for (Run.Door door : room.doors) {
                if (!run.isOpen(door)) continue;
                shown.add(run.roomAt(door.nextCellX(), door.nextCellZ()));
                doors.add(new MapDoor(door.cellX(), door.cellZ(), door.facing()));
            }
        }
        for (Run.PlacedRoom room : run.rooms) {
            if (!shown.contains(room)) continue;
            rooms.add(new MapRoom(room.minCellX, room.minCellZ, room.cellsX, room.cellsZ,
                    Math.max(0, RoomLibrary.TYPES.indexOf(room.boss ? "boss" : room.type)), room.depth, room.visited));
        }
        return new MapPacket(run.floor, rooms, doors);
    }
}
