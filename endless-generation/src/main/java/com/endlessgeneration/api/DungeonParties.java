package com.endlessgeneration.api;

import com.endlessgeneration.DungeonData;
import com.endlessgeneration.Run;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Who a player shares their dungeon run with, for add-ons. */
public final class DungeonParties {
    private DungeonParties() {}

    /**
     * Everyone in {@code player}'s run, the player included, online or not: the player alone without a party,
     * empty when the player isn't in a run.
     */
    public static List<UUID> runMateIds(ServerPlayer player) {
        Run run = DungeonData.get(player.getServer()).runOf(player.getUUID());
        return run == null ? List.of() : List.copyOf(run.members);
    }

    /** The online players among {@link #runMateIds}. */
    public static List<ServerPlayer> runMates(ServerPlayer player) {
        List<ServerPlayer> online = new ArrayList<>();
        for (UUID id : runMateIds(player)) {
            ServerPlayer p = player.getServer().getPlayerList().getPlayer(id);
            if (p != null) online.add(p);
        }
        return online;
    }
}
