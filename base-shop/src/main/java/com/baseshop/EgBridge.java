package com.baseshop;

import com.endlessgeneration.DungeonData;
import com.endlessgeneration.EndlessGeneration;
import net.minecraft.server.level.ServerPlayer;

/** Everything that touches Endless Generation. Only loaded when it's installed. */
final class EgBridge {
    private EgBridge() {}

    static boolean inDungeon(ServerPlayer p) {
        return p.level().dimension() == EndlessGeneration.DUNGEON;
    }

    /** In a run, including while dead and watching. */
    static boolean inRun(ServerPlayer p) {
        return DungeonData.get(p.getServer()).runs.containsKey(p.getUUID());
    }
}
