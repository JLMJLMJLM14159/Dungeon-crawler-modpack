package com.manacharms;

import net.minecraftforge.common.ForgeConfigSpec;

/** serverconfig/manacharms-server.toml (per world; put a copy in defaultconfigs for new worlds). */
public final class Config {
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    static { B.comment("Dash Charm").push("dash"); }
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

    public static final ForgeConfigSpec SPEC = B.build();

    private Config() {}
}
