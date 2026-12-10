package com.manadash;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    // ---- server: serverconfig/manadash-server.toml (per world; put a copy in defaultconfigs for new worlds)
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    static { B.comment("Mana").push("mana"); }
    public static final ForgeConfigSpec.DoubleValue MAX_MANA = B
            .comment("Every player's base max mana. Gear can add more with the manadash:max_mana attribute.")
            .defineInRange("maxMana", 100.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.DoubleValue MANA_REGEN = B
            .comment("Base mana regained per second. Gear can add more with the manadash:mana_regen attribute.")
            .defineInRange("manaRegen", 10.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue REGEN_DELAY = B
            .comment("Ticks after spending mana before it starts coming back (20 ticks = 1 second).")
            .defineInRange("regenDelayTicks", 20, 0, 12000);
    static { B.pop(); B.comment("Dash (Dash Charm)").push("dash"); }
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

    // ---- client: config/manadash-client.toml
    private static final ForgeConfigSpec.Builder C = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue SHOW_BAR = C
            .comment("Show the mana bar above the hunger bar.")
            .define("showManaBar", true);
    public static final ForgeConfigSpec.BooleanValue SHOW_NUMBERS = C
            .comment("Show the mana numbers (e.g. 75/100) next to the bar.")
            .define("showManaNumbers", false);
    public static final ForgeConfigSpec CLIENT_SPEC = C.build();

    private Config() {}
}
