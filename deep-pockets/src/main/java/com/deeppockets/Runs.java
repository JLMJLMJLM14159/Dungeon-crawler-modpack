package com.deeppockets;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

/** Whether a player is in an Endless Generation run. Without that mod, never: everything is Safe. */
public final class Runs {
    private static Boolean eg;

    private Runs() {}

    public static boolean egLoaded() {
        if (eg == null) eg = ModList.get().isLoaded("endlessgeneration");
        return eg;
    }

    public static boolean inRun(ServerPlayer p) {
        return egLoaded() && EgBridge.inRun(p);
    }
}
