package com.deeppockets;

import com.endlessgeneration.DungeonData;
import com.endlessgeneration.Run;
import com.endlessgeneration.api.DungeonRunEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Everything that touches Endless Generation. Only loaded when it's installed. */
final class EgBridge {
    /** Died in a run: what keepInventoryOnDeath gives back on respawn loses its temporary items. */
    static final Set<UUID> DIED = new HashSet<>();

    private EgBridge() {}

    static boolean inRun(ServerPlayer p) {
        Run run = DungeonData.get(p.getServer()).runs.get(p.getUUID());
        return run != null && run.isActive(p.getUUID());
    }

    @SubscribeEvent
    public static void onEntered(DungeonRunEvent.Entered e) {
        Storage.changed(e.getPlayer());
    }

    /** Went down to the next floor (posted on arrival, not when the boss dies): what you found is yours. */
    @SubscribeEvent
    public static void onFloorCleared(DungeonRunEvent.FloorCleared e) {
        Storage.promote(e.getPlayer());
    }

    @SubscribeEvent
    public static void onDied(DungeonRunEvent.Died e) {
        DIED.add(e.getPlayer().getUUID());
        Storage.wipe(e.getPlayer());
    }

    /** Gave up, kicked, left: the floor wasn't beaten, so only half of what was found on it is kept. */
    @SubscribeEvent
    public static void onLeft(DungeonRunEvent.Left e) {
        Storage.wipe(e.getPlayer());
    }
}
