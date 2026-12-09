package com.endlessgenerationmap;

import net.minecraftforge.common.ForgeConfigSpec;

/** config/endlessgenerationmap-client.toml */
public final class ClientConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue SHOW_MINIMAP = BUILDER
            .comment("Show the small dungeon map in the top-left corner while in the dungeon. Can also be switched on the map screen (M).")
            .define("showMinimap", true);

    public static final ForgeConfigSpec.IntValue MINIMAP_SIZE = BUILDER
            .comment("Width and height of the minimap, in GUI pixels.")
            .defineInRange("minimapSize", 80, 40, 200);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {}
}
