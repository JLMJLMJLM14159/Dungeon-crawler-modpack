package com.sturdyanvils;

/** Which items the Everlasting Seal can go on: anything that wears out and isn't unbreakable yet. */
public final class SealRules {
    private SealRules() {}

    public static boolean canSeal(boolean damageable, boolean alreadyUnbreakable) {
        return damageable && !alreadyUnbreakable;
    }
}
