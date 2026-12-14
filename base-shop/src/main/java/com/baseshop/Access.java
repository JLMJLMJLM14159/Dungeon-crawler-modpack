package com.baseshop;

import com.baseshop.core.AccessRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

/** Whether the shop opens for this player here and now. */
final class Access {
    private static final boolean EG = ModList.get().isLoaded("endlessgeneration");

    private Access() {}

    static boolean canOpen(ServerPlayer p) {
        return AccessRules.canOpen(EG && EgBridge.inDungeon(p), EG && EgBridge.inRun(p));
    }
}
