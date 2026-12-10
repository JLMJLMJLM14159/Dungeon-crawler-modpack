package com.manacharms;

import net.minecraftforge.common.ForgeConfigSpec;

/** serverconfig/manacharms-server.toml (per world; put a copy in defaultconfigs for new worlds). */
public final class Config {
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    static { B.comment("Dash Charm: press Dash (C) to dash where you're moving").push("dash"); }
    public static final ForgeConfigSpec.DoubleValue DASH_COST = B
            .comment("Mana one dash costs.")
            .defineInRange("dashCost", 25.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue DASH_COOLDOWN = B
            .comment("Ticks between dashes (20 ticks = 1 second).")
            .defineInRange("dashCooldownTicks", 10, 0, 1200);
    public static final ForgeConfigSpec.DoubleValue DASH_STRENGTH = B
            .comment("How hard a dash pushes you, in blocks per tick. 1.5 is about 5-6 blocks on the ground.")
            .defineInRange("dashStrength", 1.5, 0.1, 10.0);
    public static final ForgeConfigSpec.DoubleValue DASH_LIFT = B
            .comment("Small upward push when dashing from the ground, so the dash isn't eaten by ground friction.")
            .defineInRange("dashLift", 0.15, 0.0, 2.0);
    public static final ForgeConfigSpec.BooleanValue DASH_IN_AIR = B
            .comment("If false, you can only dash while on the ground.")
            .define("dashInAir", true);
    public static final ForgeConfigSpec.IntValue DASH_INVULNERABLE = B
            .comment("Ticks of invulnerability after a dash (0 = none).")
            .defineInRange("dashInvulnerableTicks", 0, 0, 100);
    static { B.pop(); }

    static { B.comment("Leap Charm: press Jump in mid-air to jump again").push("leap"); }
    public static final ForgeConfigSpec.DoubleValue LEAP_COST = B
            .comment("Mana per mid-air jump.")
            .defineInRange("leapCost", 15.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue LEAP_JUMPS = B
            .comment("Mid-air jumps allowed before you touch the ground again.")
            .defineInRange("leapAirJumps", 1, 1, 10);
    public static final ForgeConfigSpec.DoubleValue LEAP_STRENGTH = B
            .comment("Upward speed of a mid-air jump. A normal jump is 0.42 (about 1.25 blocks); 0.6 is about 2.3 blocks.")
            .defineInRange("leapStrength", 0.6, 0.1, 3.0);
    static { B.pop(); }

    static { B.comment("Shockwave Charm: press Shockwave (V) to knock back everything around you").push("shockwave"); }
    public static final ForgeConfigSpec.DoubleValue SHOCKWAVE_COST = B
            .comment("Mana per shockwave.")
            .defineInRange("shockwaveCost", 40.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue SHOCKWAVE_COOLDOWN = B
            .comment("Ticks between shockwaves.")
            .defineInRange("shockwaveCooldownTicks", 60, 0, 12000);
    public static final ForgeConfigSpec.DoubleValue SHOCKWAVE_RADIUS = B
            .comment("Radius in blocks.")
            .defineInRange("shockwaveRadius", 5.0, 1.0, 32.0);
    public static final ForgeConfigSpec.DoubleValue SHOCKWAVE_STRENGTH = B
            .comment("Knockback strength (a Knockback II sword hit is about 1.0).")
            .defineInRange("shockwaveStrength", 1.0, 0.0, 10.0);
    public static final ForgeConfigSpec.DoubleValue SHOCKWAVE_DAMAGE = B
            .comment("Damage to each mob hit (2 = one heart). 0 = knockback only.")
            .defineInRange("shockwaveDamage", 4.0, 0.0, 1000.0);
    static { B.pop(); }

    static { B.comment("Bloodthirst Charm: kills give you mana").push("bloodthirst"); }
    public static final ForgeConfigSpec.DoubleValue BLOODTHIRST_MANA = B
            .comment("Mana gained per kill.")
            .defineInRange("bloodthirstMana", 10.0, 0.0, 100000.0);
    static { B.pop(); }

    static { B.comment("Seeker Charm: press Seek (G) to see nearby mobs and chests through walls").push("seeker"); }
    public static final ForgeConfigSpec.DoubleValue SEEKER_COST = B
            .comment("Mana per use.")
            .defineInRange("seekerCost", 30.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue SEEKER_COOLDOWN = B
            .comment("Ticks between uses.")
            .defineInRange("seekerCooldownTicks", 200, 0, 12000);
    public static final ForgeConfigSpec.DoubleValue SEEKER_RADIUS = B
            .comment("Radius in blocks.")
            .defineInRange("seekerRadius", 12.0, 1.0, 64.0);
    public static final ForgeConfigSpec.IntValue SEEKER_DURATION = B
            .comment("How long things stay outlined, in ticks.")
            .defineInRange("seekerDurationTicks", 160, 20, 6000);
    public static final ForgeConfigSpec.BooleanValue SEEKER_CONTAINERS = B
            .comment("Also outline chests, barrels and other loot containers.")
            .define("seekerContainers", true);
    static { B.pop(); }

    static { B.comment("Mending Charm: slowly repairs the item in your main hand, using mana").push("mending"); }
    public static final ForgeConfigSpec.IntValue MENDING_RATE = B
            .comment("Durability repaired per second.")
            .defineInRange("mendingPointsPerSecond", 2, 1, 1000);
    public static final ForgeConfigSpec.DoubleValue MENDING_COST = B
            .comment("Mana per durability point.")
            .defineInRange("mendingManaPerPoint", 1.0, 0.0, 1000.0);
    public static final ForgeConfigSpec.DoubleValue MENDING_MIN_MANA = B
            .comment("Only repairs while your mana is above this fraction of max (0.5 = half), so it doesn't eat the",
                    "mana you need for other charms.")
            .defineInRange("mendingMinManaFraction", 0.5, 0.0, 1.0);
    static { B.pop(); }

    static { B.comment("Passive charms").push("passive"); }
    public static final ForgeConfigSpec.DoubleValue CRYSTAL_MANA = B
            .comment("Mana Crystal: extra max mana.")
            .defineInRange("manaCrystalMaxMana", 50.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.DoubleValue FLOWING_REGEN = B
            .comment("Flowing Charm: extra mana regeneration, as a fraction (0.5 = +50%).")
            .defineInRange("flowingRegenBonus", 0.5, 0.0, 100.0);
    public static final ForgeConfigSpec.DoubleValue GLASS_MANA = B
            .comment("Glass Charm: max mana multiplier (2 = double).")
            .defineInRange("glassManaMultiplier", 2.0, 1.0, 100.0);
    public static final ForgeConfigSpec.DoubleValue GLASS_HEALTH = B
            .comment("Glass Charm: max health multiplier (0.5 = half).")
            .defineInRange("glassHealthMultiplier", 0.5, 0.05, 1.0);
    static { B.pop(); }

    public static final ForgeConfigSpec SPEC = B.build();

    private Config() {}

    /** The value, or its default before a world's server config is loaded (e.g. tooltips on the title screen). */
    public static double v(ForgeConfigSpec.DoubleValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static int v(ForgeConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }
}
