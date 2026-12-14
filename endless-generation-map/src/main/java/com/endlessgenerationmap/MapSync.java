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
    private static final String VERSION = "4";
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

    /**
     * A party member somewhere on the same floor: where they are, the way they face, and their place in the party
     * ({@code slot}, which picks their colour, so every member sees the same colours).
     */
    public record Mate(String name, double x, double z, float yaw, int slot) {
        /** Arrow and name colours, by place in the party (you are drawn white). */
        public static final int[] COLOURS = {0xFF55FFFF, 0xFFFFDD44, 0xFFFF66CC, 0xFF66FF66, 0xFFFF8844, 0xFFAA88FF};

        public static int colour(int slot) {
            return COLOURS[Math.floorMod(slot, COLOURS.length)];
        }
    }

    /** The other party members in the dungeon, sent a few times a second. */
    public record MatesPacket(List<Mate> mates) {
        static final MatesPacket EMPTY = new MatesPacket(List.of());

        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(mates.size());
            for (Mate m : mates) {
                buf.writeUtf(m.name, 64);
                buf.writeDouble(m.x);
                buf.writeDouble(m.z);
                buf.writeFloat(m.yaw);
                buf.writeVarInt(m.slot);
            }
        }

        static MatesPacket decode(FriendlyByteBuf buf) {
            int n = buf.readVarInt();
            List<Mate> mates = new ArrayList<>(n);
            for (int i = 0; i < n; i++)
                mates.add(new Mate(buf.readUtf(64), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readVarInt()));
            return new MatesPacket(mates);
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.endlessgenerationmap.client.ClientMap.setMates(this));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Where the boss room is, for a player wearing the seeker's circlet; {@code hint} null = nothing to show. */
    public record BossPacket(BossHint hint) {
        static final BossPacket NONE = new BossPacket(null);

        void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(hint != null);
            if (hint != null) hint.encode(buf);
        }

        static BossPacket decode(FriendlyByteBuf buf) {
            return new BossPacket(buf.readBoolean() ? BossHint.decode(buf) : null);
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.endlessgenerationmap.client.ClientMap.setBoss(this));
            ctx.get().setPacketHandled(true);
        }
    }

    /** What boss hint each player was last sent (absent = none). */
    private static final Map<UUID, BossHint> LAST_BOSS = new HashMap<>();

    /** The boss room for the player's run: the room once it's placed, a guess at the floor's edge before that. */
    static BossHint bossHint(Run run) {
        for (Run.PlacedRoom r : run.rooms)
            if (r.boss) return BossHint.room(r.minCellX, r.minCellZ, r.cellsX, r.cellsZ);
        return BossHint.estimate(run.startCellX(), run.startCellZ(), run.bossDirection.getStepX(),
                run.bossDirection.getStepZ(), run.floorSize);
    }

    /** Sends the player where the boss room is while they wear the seeker's circlet (and nothing once they don't). */
    public static void updateBoss(ServerPlayer player, Run run) {
        BossHint hint = SeekersCirclet.worn(player) && run.isActive(player.getUUID()) ? bossHint(run) : null;
        if (java.util.Objects.equals(hint, LAST_BOSS.get(player.getUUID()))) return;
        if (hint == null) LAST_BOSS.remove(player.getUUID());
        else LAST_BOSS.put(player.getUUID(), hint);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BossPacket(hint));
    }

    /** Players who were last sent some mates, so an empty list is sent once when the last one leaves. */
    private static final java.util.Set<UUID> HAD_MATES = new java.util.HashSet<>();

    /** Sends the player where the other members of their run are, if they're in the dungeon too. */
    public static void updateMates(ServerPlayer player, Run run) {
        List<Mate> mates = new ArrayList<>();
        int slot = 0;
        for (UUID id : run.members) {
            slot++;
            if (id.equals(player.getUUID()) || !run.isActive(id)) continue;
            ServerPlayer m = player.getServer().getPlayerList().getPlayer(id);
            if (m == null || m.level() != player.level()) continue;
            mates.add(new Mate(m.getGameProfile().getName(), m.getX(), m.getZ(), m.getYRot(), slot));
        }
        if (mates.isEmpty() && !HAD_MATES.remove(player.getUUID())) return;
        if (!mates.isEmpty()) HAD_MATES.add(player.getUUID());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MatesPacket(mates));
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
        CHANNEL.messageBuilder(MatesPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MatesPacket::encode)
                .decoder(MatesPacket::decode)
                .consumerMainThread(MatesPacket::handle)
                .add();
        CHANNEL.messageBuilder(BossPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BossPacket::encode)
                .decoder(BossPacket::decode)
                .consumerMainThread(BossPacket::handle)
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
        HAD_MATES.remove(player.getUUID());
        LAST_BOSS.remove(player.getUUID());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), MapPacket.EMPTY);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), MatesPacket.EMPTY);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), BossPacket.NONE);
    }

    /** Clears the player's map if they were sent one (their run has ended). */
    public static void clearIfSent(ServerPlayer player) {
        if (LAST_SENT.containsKey(player.getUUID())) clear(player);
    }

    public static void forget(UUID player) {
        LAST_SENT.remove(player);
        LAST_BOSS.remove(player);
        HAD_MATES.remove(player);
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
