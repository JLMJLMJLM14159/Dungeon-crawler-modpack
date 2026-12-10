package com.manabar;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    // ---- server: serverconfig/manabar-server.toml (per world; put a copy in defaultconfigs for new worlds)
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.DoubleValue MAX_MANA = B
            .comment("Every player's base max mana. Gear can add more with the manabar:max_mana attribute.")
            .defineInRange("maxMana", 100.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.DoubleValue MANA_REGEN = B
            .comment("Base mana regained per second. Gear can add more with the manabar:mana_regen attribute.")
            .defineInRange("manaRegen", 10.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue REGEN_DELAY = B
            .comment("Ticks after spending mana before it starts coming back (20 ticks = 1 second).")
            .defineInRange("regenDelayTicks", 20, 0, 12000);
    public static final ForgeConfigSpec SPEC = B.build();

    // ---- client: config/manabar-client.toml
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
