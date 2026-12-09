package com.endlessgenerationmap;

import net.minecraftforge.common.ForgeConfigSpec;

/** config/endlessgenerationmap-client.toml */
public final class ClientConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue SHOW_MINIMAP = BUILDER
            .comment("Show the small dungeon map in a corner of the screen while in the dungeon. Can also be switched on the map screen (M).")
            .define("showMinimap", true);

    public static final ForgeConfigSpec.IntValue MINIMAP_SIZE = BUILDER
            .comment("Width and height of the minimap, in GUI pixels.")
            .defineInRange("minimapSize", 80, 40, 200);

    public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    public static final ForgeConfigSpec.EnumValue<Corner> MINIMAP_CORNER = BUILDER
            .comment("Which corner of the screen the minimap is in. In the top right it moves down below any potion",
                     "effect icons. Allowed: TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT.")
            .defineEnum("minimapCorner", Corner.TOP_RIGHT);

    public static final ForgeConfigSpec.IntValue MINIMAP_OFFSET_X = BUILDER
            .comment("Extra distance of the minimap from the side of the screen, in GUI pixels (4 is always added).")
            .defineInRange("minimapOffsetX", 0, 0, 1000);

    public static final ForgeConfigSpec.IntValue MINIMAP_OFFSET_Y = BUILDER
            .comment("Extra distance of the minimap from the top or bottom of the screen, in GUI pixels (4 is always added).")
            .defineInRange("minimapOffsetY", 0, 0, 1000);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {}
}
