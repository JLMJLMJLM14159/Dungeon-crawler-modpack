package com.deeppockets;

import com.endlessgeneration.DungeonData;
import com.endlessgeneration.api.DungeonParties;
import com.endlessgeneration.api.DungeonRunEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Everything that touches Endless Generation. Only loaded when it's installed. */
final class EgBridge {
    /** Died in a run: on respawn, Temporary is halved if they're out of the run by then (see Routes.halveAfterDeath). */
    static final Set<UUID> DIED = new HashSet<>();

    private EgBridge() {}

    /** In a run, including while dead and watching (their Temporary waits for the floor to be beaten). */
    static boolean inRun(ServerPlayer p) {
        return DungeonData.get(p.getServer()).runs.containsKey(p.getUUID());
    }

    /** A strongbox was used: every run-mate's Temporary becomes Safe; offline mates get it when they log in. */
    static void strongbox(ServerPlayer user) {
        for (UUID id : DungeonParties.runMateIds(user)) {
            ServerPlayer mate = user.getServer().getPlayerList().getPlayer(id);
            if (mate == null) {
                PocketsData.get(user.getServer()).pending.add(id);
                PocketsData.get(user.getServer()).setDirty();
                continue;
            }
            Storage.promote(mate);
            mate.sendSystemMessage(Component.translatable("deeppockets.strongbox.used"));
        }
    }

    @SubscribeEvent
    public static void onEntered(DungeonRunEvent.Entered e) {
        Storage.changed(e.getPlayer());
    }

    /** Went down to the next floor (posted on arrival, not when the boss dies): what you found is yours. */
    @SubscribeEvent
    public static void onFloorCleared(DungeonRunEvent.FloorCleared e) {
        SafeEntities.returnOwned(e.getPlayer());   // the old floor is about to be cleared away
        Storage.promote(e.getPlayer());
    }

    @SubscribeEvent
    public static void onDied(DungeonRunEvent.Died e) {
        DIED.add(e.getPlayer().getUUID());   // Temporary stays as it is for now
    }

    /** Gave up, kicked, left: the floor wasn't beaten, so only half of what was found on it is kept. */
    @SubscribeEvent
    public static void onLeft(DungeonRunEvent.Left e) {
        SafeEntities.returnOwned(e.getPlayer());   // Safe things left lying in the dungeon
        Storage.wipe(e.getPlayer());
    }
}
