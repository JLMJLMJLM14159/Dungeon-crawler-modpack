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

    /** Items taken out of Temporary carry a mark, so they're still temporary on the hotbar. */
    public static boolean markOnTakeOut(Section from) {
        return from == Section.TEMP;
    }
}
