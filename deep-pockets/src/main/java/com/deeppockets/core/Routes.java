package com.deeppockets.core;

/** Where items go. "In a run" means in an Endless Generation run; without that mod nothing is ever temporary. */
public final class Routes {
    public enum Section { SAFE, TEMP }

    private Routes() {}

    /** Picked up, looted or given: during a run it's what you found on this floor. */
    public static Section pickup(boolean inRun) {
        return inRun ? Section.TEMP : Section.SAFE;
    }

    /** Put away by the player (from the hotbar, the cursor, a crafting grid): it stays what it was. */
    public static Section putAway(boolean inRun, boolean marked) {
        return inRun && marked ? Section.TEMP : Section.SAFE;
    }

    /**
     * Shift-clicked out of a container's slot straight into storage. During a run that's a find (Temporary), unless
     * the container is a reward chest (a safe chest): then it keeps what it was, like putting away.
     */
    public static Section fromContainer(boolean inRun, boolean rewardMenu, boolean marked) {
        return rewardMenu ? putAway(inRun, marked) : pickup(inRun);
    }

    /** Temporary items stay in storage until they're safe: they can be seen, not taken out. */
    public static boolean canTakeOut(Section from) {
        return from == Section.SAFE;
    }

    /**
     * A marked (temporary) item can't be held: on the hotbar, armour, offhand or cursor it goes back into Temporary.
     */
    public static boolean canHold(boolean marked) {
        return !marked;
    }

    /**
     * Respawning after dying in a run: Temporary stays Temporary while the player is still in it (a run-mate is still
     * going), and is halved once they're out (solo, last one down, or the run is over).
     */
    public static boolean halveAfterDeath(boolean stillInRun) {
        return !stillInRun;
    }
}
