package com.endlessgeneration;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Everything the mod remembers, saved in the overworld's data folder (data/endlessgeneration.dat). */
public final class DungeonData extends SavedData {
    public record ReturnPoint(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot) {}

    /** Active runs, by player. */
    public final Map<UUID, Run> runs = new HashMap<>();
    /** Each player's area of the dungeon dimension (assigned on their first run). */
    public final Map<UUID, Integer> slots = new HashMap<>();
    /** Where to send each player back to. Kept after a run ends, for players who left mid-run. */
    public final Map<UUID, ReturnPoint> returnPoints = new HashMap<>();
    /** Rooms of finished runs that still have to be turned back into air. */
    public final Deque<BoundingBox> pendingClear = new ArrayDeque<>();
    /** Players whose run ended while they were offline: tell them next time they join. */
    public final Set<UUID> endedWhileAway = new HashSet<>();
    /** Each player's checkpoint floor (set with a Waystone). Missing = none: runs start on floor 1. */
    /** The checkpoint floor (set with a Waystone), one for the whole world. 0 = none. */
    public int checkpoint;
    /** Game modes to give back to players who were spectating (dead, in a party run) when the run ended while they were offline. */
    public final Map<UUID, String> restoreModes = new HashMap<>();
    /** Parties (see /party). */
    public PartyBook parties = new PartyBook();

    public static DungeonData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                DungeonData::load, DungeonData::new, EndlessGeneration.MOD_ID);
    }

    /** The run a player is in, or null. */
    public Run runOf(UUID player) {
        return runs.get(player);
    }

    public int checkpoint() {
        return checkpoint;
    }

    /**
     * The player's area of the dungeon. If a party run started by this player is still going there without them,
     * they get a new area.
     */
    public int slotFor(UUID player) {
        Integer slot = slots.get(player);
        if (slot != null && runs.values().stream().noneMatch(r -> r.slot == slot)) return slot;
        int next = slots.values().stream().mapToInt(Integer::intValue).max().orElse(-1) + 1;
        slots.put(player, next);
        setDirty();
        return next;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag runList = new ListTag();
        for (Run run : new java.util.LinkedHashSet<>(runs.values())) runList.add(run.save());   // a party's run once
        tag.put("runs", runList);

        CompoundTag slotTag = new CompoundTag();
        slots.forEach((uuid, slot) -> slotTag.putInt(uuid.toString(), slot));
        tag.put("slots", slotTag);

        CompoundTag returns = new CompoundTag();
        returnPoints.forEach((uuid, rp) -> {
            CompoundTag r = new CompoundTag();
            r.putString("dim", rp.dimension().location().toString());
            r.putDouble("x", rp.pos().x);
            r.putDouble("y", rp.pos().y);
            r.putDouble("z", rp.pos().z);
            r.putFloat("yRot", rp.yRot());
            r.putFloat("xRot", rp.xRot());
            returns.put(uuid.toString(), r);
        });
        tag.put("returns", returns);

        ListTag clear = new ListTag();
        for (BoundingBox box : pendingClear) {
            CompoundTag b = new CompoundTag();
            b.putIntArray("box", Run.boxToArray(box));
            clear.add(b);
        }
        tag.put("pendingClear", clear);

        ListTag away = new ListTag();
        for (UUID uuid : endedWhileAway) {
            CompoundTag a = new CompoundTag();
            a.putUUID("id", uuid);
            away.add(a);
        }
        tag.put("endedWhileAway", away);
        tag.putInt("worldCheckpoint", checkpoint);
        ListTag partyList = new ListTag();
        for (List<UUID> members : parties.toLists()) {
            ListTag ms = new ListTag();
            for (UUID m : members) ms.add(net.minecraft.nbt.NbtUtils.createUUID(m));
            partyList.add(ms);
        }
        tag.put("parties", partyList);
        CompoundTag modes = new CompoundTag();
        restoreModes.forEach((id, mode) -> modes.putString(id.toString(), mode));
        tag.put("restoreModes", modes);
        return tag;
    }

    private static DungeonData load(CompoundTag tag) {
        DungeonData data = new DungeonData();
        for (Tag t : tag.getList("runs", Tag.TAG_COMPOUND)) {
            Run run = Run.load((CompoundTag) t);
            for (UUID m : run.members) data.runs.put(m, run);
        }
        CompoundTag slotTag = tag.getCompound("slots");
        for (String key : slotTag.getAllKeys()) data.slots.put(UUID.fromString(key), slotTag.getInt(key));
        CompoundTag returns = tag.getCompound("returns");
        for (String key : returns.getAllKeys()) {
            CompoundTag r = returns.getCompound(key);
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(r.getString("dim")));
            data.returnPoints.put(UUID.fromString(key), new ReturnPoint(dim,
                    new Vec3(r.getDouble("x"), r.getDouble("y"), r.getDouble("z")), r.getFloat("yRot"), r.getFloat("xRot")));
        }
        for (Tag t : tag.getList("pendingClear", Tag.TAG_COMPOUND)) {
            data.pendingClear.add(Run.boxFromArray(((CompoundTag) t).getIntArray("box")));
        }
        for (Tag t : tag.getList("endedWhileAway", Tag.TAG_COMPOUND)) {
            data.endedWhileAway.add(((CompoundTag) t).getUUID("id"));
        }
        if (tag.contains("worldCheckpoint")) data.checkpoint = tag.getInt("worldCheckpoint");
        else {
            // Saved before checkpoints were for the whole world: keep the deepest player checkpoint.
            CompoundTag cps = tag.getCompound("checkpoints");
            data.checkpoint = Checkpoints.fromOldPerPlayer(cps.getAllKeys().stream().map(cps::getInt).toList());
        }
        List<List<UUID>> partyLists = new java.util.ArrayList<>();
        for (Tag p : tag.getList("parties", Tag.TAG_LIST)) {
            List<UUID> ms = new java.util.ArrayList<>();
            for (Tag id : (ListTag) p) ms.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
            partyLists.add(ms);
        }
        data.parties = PartyBook.fromLists(partyLists);
        CompoundTag modes = tag.getCompound("restoreModes");
        for (String key : modes.getAllKeys()) data.restoreModes.put(UUID.fromString(key), modes.getString(key));
        return data;
    }
}
