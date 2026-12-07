package com.optionaltemplateworld;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.ConfigValue<String> TEMPLATE_FOLDER = BUILDER
            .comment("Folder (relative to the game/instance directory, or absolute) that holds the world template .zip files.")
            .define("templateFolder", "worldtemplates");

    public static final ForgeConfigSpec.ConfigValue<String> DEFAULT_TEMPLATE = BUILDER
            .comment("Template selected by default (file name with or without .zip).",
                    "Leave empty to pick the first template alphabetically.")
            .define("defaultTemplate", "");

    public static final ForgeConfigSpec.BooleanValue DEFAULT_WORLD_TYPE = BUILDER
            .comment("If true, \"Template World\" is pre-selected as the World Type on the Create New World screen.")
            .define("makeDefaultWorldType", false);

    public static final ForgeConfigSpec.BooleanValue APPLY_SCREEN_SETTINGS = BUILDER
            .comment("If true, the game mode, difficulty, hardcore and 'Allow Cheats' chosen on the Create World screen",
                    "overwrite the values saved in the template's level.dat. If false, the template's own values are kept.")
            .define("applyCreateScreenSettings", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {}
}
