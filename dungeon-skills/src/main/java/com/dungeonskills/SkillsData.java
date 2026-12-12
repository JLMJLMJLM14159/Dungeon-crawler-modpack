package com.dungeonskills;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The deepest floor each player has beaten the boss of (for permanent points). Kept with the world, not the player,
 * so dying and respawning can't lose it. */
public final class SkillsData extends SavedData {
    private final Map<UUID, Integer> deepest = new HashMap<>();

    public static SkillsData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SkillsData::load, SkillsData::new, "dungeonskills_data");
    }

    public int deepest(UUID player) { return deepest.getOrDefault(player, 0); }

    public void setDeepest(UUID player, int floor) {
        deepest.put(player, floor);
        setDirty();
    }

    private static SkillsData load(CompoundTag t) {
        SkillsData d = new SkillsData();
        CompoundTag m = t.getCompound("deepest");
        for (String k : m.getAllKeys()) d.deepest.put(UUID.fromString(k), m.getInt(k));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        CompoundTag m = new CompoundTag();
        deepest.forEach((k, v) -> m.putInt(k.toString(), v));
        t.put("deepest", m);
        return t;
    }
}
