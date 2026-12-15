package com.endlessgeneration;

/**
 * How much tougher dungeon mobs are for a bigger party: a solo factor (below 1 = easier than vanilla) plus a step for
 * every extra player. Applied on top of the floor and boss scaling. See config soloHealth, soloDamage and the
 * *PerExtraPlayer settings.
 */
public final class PartyScaling {
    private PartyScaling() {}

    /** Mob and boss health multiplier for a run with {@code players} players. */
    public static double health(int players, double solo, double perExtraPlayer) {
        return solo + perExtraPlayer * extra(players);
    }

    /** Multiplier for the damage dungeon mobs and bosses deal. */
    public static double damage(int players, double solo, double perExtraPlayer) {
        return solo + perExtraPlayer * extra(players);
    }

    /** A room mob's chance to be there: higher with more players, never above 1. Always-there mobs stay as they are. */
    public static float chance(float base, int players, double perExtraPlayer) {
        if (base >= 1f) return base;
        return (float) Math.min(1.0, base * (1 + perExtraPlayer * extra(players)));
    }

    private static int extra(int players) {
        return Math.max(players, 1) - 1;
    }
}
