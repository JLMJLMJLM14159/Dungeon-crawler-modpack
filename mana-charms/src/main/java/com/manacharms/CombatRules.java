package com.manacharms;

/** The decisions the combat rings and charms make, as plain Java (tested without Minecraft). */
public final class CombatRules {
    private CombatRules() {}

    /**
     * A melee hit: a player hit it directly (not with an arrow), and it isn't magic (a ring's damage, whose direct
     * entity is also the player).
     */
    public static boolean melee(boolean attackerIsPlayer, boolean directIsAttacker, boolean magic) {
        return attackerIsPlayer && directIsAttacker && !magic;
    }

    /**
     * Thorns Ring hits back: there's a living attacker, it isn't you, and the damage wasn't magic or thorns (so rings
     * and two Thorns wearers can't set each other off forever).
     */
    public static boolean thorns(boolean hasLivingAttacker, boolean attackerIsSelf, boolean magicOrThorns) {
        return hasLivingAttacker && !attackerIsSelf && !magicOrThorns;
    }

    /** Vampire Ring: health back for a hit that did {@code damage} to a mob that had {@code targetHealth} left. */
    public static float vampireHeal(float damage, float targetHealth, double fraction) {
        float dealt = Math.min(damage, targetHealth);
        return dealt <= 0 ? 0f : (float) (dealt * fraction);
    }

    /** The hit does damage (a shield-blocked hit does none, so on-hit rings leave it alone). */
    public static boolean landed(float amount) {
        return amount > 0;
    }

    /**
     * The hit is on the mob the player swung at, not one caught by the sweep. {@code swingTick} is the game time of the
     * player's last swing and {@code sameTarget} whether it was at this mob; with no swing this tick (another mod's
     * melee), it counts.
     */
    public static boolean mainTarget(long now, long swingTick, boolean sameTarget) {
        return swingTick != now || sameTarget;
    }

    /** A cooldown has run out, or the thing was never used (so it works in a new world's first seconds too). */
    public static boolean offCooldown(boolean used, long now, long lastUsed, int cooldownTicks) {
        return !used || now - lastUsed >= cooldownTicks;
    }

    /** Last Stand Ring: you survive the hit, end up below the threshold, and it's off cooldown. */
    public static boolean lastStand(float healthAfter, float maxHealth, double threshold, boolean ready) {
        return healthAfter > 0 && healthAfter < maxHealth * threshold && ready;
    }

    /** Marksman Charm: arrow damage with the bonus added. */
    public static float marksman(float damage, double bonus) {
        return (float) (damage * (1 + bonus));
    }

    /** A ring or charm's number at a power (1 = as configured; an add-on such as a levelling mod raises it). */
    public static double scale(double base, double power) {
        return base * Math.max(1.0, power);
    }

    /** The same for whole numbers (ticks, seconds, points), rounded. */
    public static int scale(int base, double power) {
        return (int) Math.round(base * Math.max(1.0, power));
    }
}
