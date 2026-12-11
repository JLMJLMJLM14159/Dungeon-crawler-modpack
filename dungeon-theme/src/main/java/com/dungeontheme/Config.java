package com.dungeontheme;

import java.util.List;
import com.dungeontheme.client.ScreenNames;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

/** config/dungeontheme-client.toml */
public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Give every menu the dark dungeon look. Set to false for the normal grey menus.")
            .define("enabled", true);
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> SKIP_TEXTURES = BUILDER
            .comment("Menu textures to leave as they are, e.g. [\"somemod:textures/gui/bench.png\"].")
            .defineListAllowEmpty("skipTextures", List.of(), o -> o instanceof String);
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> SKIP_SCREENS = BUILDER
            .comment("Screens to leave as they are, by class name (full or simple), or a whole package ending in .*",
                    "e.g. [\"SomeModBenchScreen\", \"somemod.client.gui.*\"]. Guide books (Patchouli) are skipped by default.")
            .defineListAllowEmpty("skipScreens", List.of("vazkii.patchouli.*"), o -> o instanceof String);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {
    }

    public static boolean enabled() {
        return !SPEC.isLoaded() || ENABLED.get();
    }

    public static boolean skipTexture(ResourceLocation texture) {
        return SPEC.isLoaded() && SKIP_TEXTURES.get().contains(texture.toString());
    }

    public static boolean skipScreen(Screen screen) {
        if (!SPEC.isLoaded()) {
            return false;
        }
        return ScreenNames.matches(SKIP_SCREENS.get(), screen.getClass().getName());
    }
}
