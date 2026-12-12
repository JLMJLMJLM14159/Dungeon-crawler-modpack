package com.dungeonskills;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue RESPEC_COST;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        RESPEC_COST = b.comment("Emeralds /respec costs (taken from the hotbar, offhand and normal inventory slots).")
                .defineInRange("respecCost", 16, 0, 640);
        SPEC = b.build();
    }

    private Config() {}
}
