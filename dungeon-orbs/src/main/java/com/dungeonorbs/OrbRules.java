package com.dungeonorbs;

/** Which orb (if any) a kill drops, from one random roll in [0, 1). */
public final class OrbRules {
    public enum Kind { HEALTH, MANA, BUFF }

    private OrbRules() {}

    /**
     * Health covers [0, health), mana the next {@code mana} (nothing there when Mana Bar isn't installed), buff the
     * next {@code buff}; above that, no orb.
     */
    public static Kind pick(double roll, double health, double mana, double buff, boolean manaAvailable) {
        if (roll < health) return Kind.HEALTH;
        if (roll < health + mana) return manaAvailable ? Kind.MANA : null;
        if (roll < health + mana + buff) return Kind.BUFF;
        return null;
    }

    /**
     * Whether a killed mob may drop an orb: not one from a spawner (this mod's own flag) and not one Endless Generation
     * flags as giving no extra rewards (spawner and challenge-wave mobs).
     */
    public static boolean canDrop(net.minecraft.nbt.CompoundTag persistentData) {
        return !persistentData.getBoolean("dungeonorbs_spawner") && !persistentData.getBoolean("endlessgeneration_spawner");
    }
}
