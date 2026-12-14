package com.baseshop.core;

/** The shop is a base thing: closed in the dungeon and while the player is in a run. */
public final class AccessRules {
    private AccessRules() {}

    public static boolean canOpen(boolean inDungeonDimension, boolean inRun) {
        return !inDungeonDimension && !inRun;
    }
}
