package com.deeppockets;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Everyone's storage, saved with the world (data/deeppockets.dat). Kept apart from the player, so dying never drops it. */
public final class PocketsData extends SavedData {
    private final Map<UUID, Pockets> players = new HashMap<>();

    public static PocketsData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PocketsData::load, PocketsData::new, DeepPockets.MOD_ID);
    }

    public static Pockets of(ServerPlayer p) {
        return get(p.getServer()).players.computeIfAbsent(p.getUUID(), id -> new Pockets());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag all = new CompoundTag();
        players.forEach((id, p) -> all.put(id.toString(), p.save()));
        tag.put("players", all);
        return tag;
    }

    private static PocketsData load(CompoundTag tag) {
        PocketsData d = new PocketsData();
        CompoundTag all = tag.getCompound("players");
        for (String key : all.getAllKeys()) d.players.put(UUID.fromString(key), Pockets.load(all.getCompound(key)));
        return d;
    }
}
