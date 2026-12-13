package com.deeppockets;

import com.deeppockets.core.PendingPromotions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everyone's storage, saved with the world (data/deeppockets.dat). Kept apart from the player, so dying never drops it. */
public final class PocketsData extends SavedData {
    private final Map<UUID, Pockets> players = new HashMap<>();
    /** Run-mates who were offline when a strongbox was used. */
    public final PendingPromotions pending = new PendingPromotions();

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
        ListTag pend = new ListTag();
        for (String id : pending.save()) pend.add(StringTag.valueOf(id));
        tag.put("pending", pend);
        return tag;
    }

    private static PocketsData load(CompoundTag tag) {
        PocketsData d = new PocketsData();
        CompoundTag all = tag.getCompound("players");
        for (String key : all.getAllKeys()) d.players.put(UUID.fromString(key), Pockets.load(all.getCompound(key)));
        List<String> pend = new ArrayList<>();
        for (Tag t : tag.getList("pending", Tag.TAG_STRING)) pend.add(t.getAsString());
        d.pending.load(pend);
        return d;
    }
}
