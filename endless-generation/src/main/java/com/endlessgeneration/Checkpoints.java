package com.endlessgeneration;

/** Checkpoint rules (set with a Waystone). Plain Java so they can be tested on their own. */
public final class Checkpoints {
    private Checkpoints() {}

    /** A Waystone only works on a floor deeper than the player's checkpoint. */
    public static boolean canSet(int floor, int checkpoint) {
        return floor > Math.max(1, checkpoint);
    }

    /** The world's checkpoint from a save made when every player had their own: the deepest of them (0 = none). */
    public static int fromOldPerPlayer(java.util.Collection<Integer> perPlayer) {
        return perPlayer.stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    /** The floor a new run starts on. 0 = no checkpoint saved. */
    public static int startFloor(int checkpoint) {
        return Math.max(1, checkpoint);
    }
}
