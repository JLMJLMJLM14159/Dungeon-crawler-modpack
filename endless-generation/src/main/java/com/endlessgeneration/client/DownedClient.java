package com.endlessgeneration.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Pose;

/** Downed: the player crawls on their own screen too. */
public final class DownedClient {
    private DownedClient() {}

    public static void set(boolean down) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.setForcedPose(down ? Pose.SWIMMING : null);
    }
}
