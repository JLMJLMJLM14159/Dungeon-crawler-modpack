package com.endlessgeneration;

/** When a player goes down instead of dying, and when they can be revived (plain Java, tested). */
public final class DownRules {
    private DownRules() {}

    /**
     * Whether a lethal hit leaves the player downed: in a run (and playing), not a hit nothing survives (the void,
     * /kill), not already down, with at least one run-mate still up to revive them, and downing turned on.
     */
    public static boolean goesDown(boolean playingInRun, boolean unstoppable, boolean alreadyDown, int matesUp, int downedSeconds) {
        return playingInRun && !unstoppable && !alreadyDown && matesUp > 0 && downedSeconds > 0;
    }

    /** Whole seconds left before bleeding out, rounded up (game ticks). */
    public static int secondsLeft(long downedAt, long now, int downedSeconds) {
        long left = downedAt + downedSeconds * 20L - now;
        return (int) Math.max(0, (left + 19) / 20);
    }

    public static boolean bledOut(long downedAt, long now, int downedSeconds) {
        return now - downedAt >= downedSeconds * 20L;
    }

    /** A right-click revives when the one clicked is down and the one clicking is an up member of the same run. */
    public static boolean canRevive(boolean targetDown, boolean sameRun, boolean reviverDown) {
        return targetDown && sameRun && !reviverDown;
    }
}
