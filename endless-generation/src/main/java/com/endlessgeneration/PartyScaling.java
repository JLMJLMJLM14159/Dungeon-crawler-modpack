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

    /**
     * Minecraft caps max health (1024). A mob meant to have more takes this share of each hit instead, so it's as
     * tough as intended. 1 for a mob under the cap.
     */
    public static double damageTaken(double intendedMaxHealth, double cap) {
        return intendedMaxHealth > cap ? cap / intendedMaxHealth : 1.0;
    }

    /** An attribute's value without the cap: (base + adds) x (1 + multiply-base amounts) x each (1 + multiply-total). */
    public static double uncapped(double base, double[] add, double[] multiplyBase, double[] multiplyTotal) {
        double v = base;
        for (double a : add) v += a;
        double m = 1;
        for (double a : multiplyBase) m += a;
        v *= m;
        for (double a : multiplyTotal) v *= 1 + a;
        return v;
    }

    private static int extra(int players) {
        return Math.max(players, 1) - 1;
    }
}
