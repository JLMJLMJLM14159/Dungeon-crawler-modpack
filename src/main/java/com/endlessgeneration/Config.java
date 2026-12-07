package com.endlessgeneration;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue KEEP_INVENTORY = BUILDER
            .comment("If true, players keep their items and XP when they die in the dungeon.")
            .define("keepInventoryOnDeath", true);

    public static final ForgeConfigSpec.IntValue CLEAR_ROOMS_PER_TICK = BUILDER
            .comment("How many rooms of a finished run are cleared per game tick (higher = faster cleanup, more lag).")
            .defineInRange("clearRoomsPerTick", 4, 1, 64);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {}
}
