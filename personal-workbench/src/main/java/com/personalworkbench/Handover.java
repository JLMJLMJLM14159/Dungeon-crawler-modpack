package com.personalworkbench;

/**
 * Whether a workbench menu still takes edits and crafts that were queued for the next server tick. Once the item has
 * been handed back (close, death, logout), a late one would put a second copy of the item into the menu, so it's dropped.
 */
public final class Handover {
    private boolean done;

    /** The item has gone back to the player; nothing more goes into this menu. */
    public void finish() {
        done = true;
    }

    public boolean acceptsQueuedChange(boolean playerAlive) {
        return !done && playerAlive;
    }
}
