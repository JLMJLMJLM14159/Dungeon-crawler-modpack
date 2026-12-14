package com.endlessgenerationmap;

import com.endlessgeneration.DungeonData;
import com.endlessgeneration.Run;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Keeps every player's map up to date. Endless Generation remembers which rooms each player has been in; this just
 * sends the map whenever that changes, and clears it when the run ends.
 */
public final class ServerEvents {
    private ServerEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 5 != 1) return; // just after Endless Generation's own update
        DungeonData data = DungeonData.get(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Run run = data.runs.get(player.getUUID());
            if (run == null) MapSync.clearIfSent(player);
            else {
                MapSync.update(player, run, false);
                MapSync.updateMates(player, run);
                MapSync.updateBoss(player, run);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        MapSync.forget(event.getEntity().getUUID()); // send the whole map again on the next update
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MapSync.forget(event.getEntity().getUUID());
    }
}
