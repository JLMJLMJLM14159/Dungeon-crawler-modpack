package com.endlessgeneration;

/** Checkpoint rules (set with a Waystone). Plain Java so they can be tested on their own. */
public final class Checkpoints {
    private Checkpoints() {}

    /** A Waystone only works on a floor deeper than the player's checkpoint. */
    public static boolean canSet(int floor, int checkpoint) {
        return floor > Math.max(1, checkpoint);
    }

    /** The floor a new run starts on. 0 = no checkpoint saved. */
    public static int startFloor(int checkpoint) {
        return Math.max(1, checkpoint);
    }
}
