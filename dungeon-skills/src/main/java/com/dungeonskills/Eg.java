package com.dungeonskills;

import com.endlessgeneration.DungeonData;
import com.endlessgeneration.EndlessGeneration;
import com.endlessgeneration.Run;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What Dungeon Skills reads from Endless Generation's runs. */
final class Eg {
    private Eg() {}

    static @Nullable Run run(ServerPlayer p) {
        Run run = DungeonData.get(p.getServer()).runs.get(p.getUUID());
        return run != null && run.isActive(p.getUUID()) ? run : null;
    }

    static boolean inRun(ServerPlayer p) { return run(p) != null; }

    /** A member of any run, even one they're only spectating after dying. */
    static boolean inAnyRun(ServerPlayer p) { return DungeonData.get(p.getServer()).runs.containsKey(p.getUUID()); }

    static boolean inDungeon(ServerPlayer p) { return p.level().dimension() == EndlessGeneration.DUNGEON; }

    /** Online members of the run who are still in it (alive, not given up). */
    static List<ServerPlayer> activeMembers(ServerPlayer p, Run run) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : run.members) {
            ServerPlayer m = p.getServer().getPlayerList().getPlayer(id);
            if (m != null && run.isActive(id)) out.add(m);
        }
        return out;
    }

    static boolean isBoss(Run run, UUID mob) {
        for (Run.PlacedRoom r : run.rooms) if (r.boss && r.bossMobs.contains(mob)) return true;
        return false;
    }
}
