package com.dungeonskills.core;

/** How much XP a kill or a hit is worth, and which subclass tree a hit counts for. */
public final class Xp {
    public enum Kind { MELEE, RANGED, MAGIC, NONE }

    /** A floor boss is worth this many times its max health. */
    public static final int BOSS_MULTIPLIER = 10;

    private Xp() {}

    /**
     * @param playerAttack     the damage type is a player's attack (a swing)
     * @param projectile       the damage type is a projectile (arrow, trident, thrown knife...)
     * @param magic            the damage type is magic or indirect magic
     * @param directIsAttacker the damage came straight from the player (not a potion they threw, say)
     */
    public static Kind classify(boolean playerAttack, boolean projectile, boolean magic, boolean directIsAttacker) {
        if (projectile) return Kind.RANGED;
        if (playerAttack) return Kind.MELEE;
        if (magic && directIsAttacker) return Kind.MAGIC;
        return Kind.NONE;
    }

    public static int kill(float maxHealth, boolean boss, double bonus) {
        return (int) Math.round(maxHealth * (boss ? BOSS_MULTIPLIER : 1) * (1 + bonus));
    }

    /** Damage past the mob's remaining health doesn't count. */
    public static int damage(float dealt, float healthBefore, double bonus) {
        return (int) Math.round(Math.min(dealt, healthBefore) * (1 + bonus));
    }

    public static Kind kindFor(Picks.SubPick sub) {
        return switch (sub) {
            case BULWARK, SHADOW -> Kind.MELEE;
            case ARCHER -> Kind.RANGED;
            case WIZARD -> Kind.MAGIC;
        };
    }
}
