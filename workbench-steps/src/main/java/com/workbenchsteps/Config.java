package com.workbenchsteps;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client settings (config/workbenchsteps-client.toml). */
public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.BooleanValue USE_STEPS_SCREEN = BUILDER
            .comment("Use the step-by-step workbench screen. false = Truly Modular's own screen, as without this mod.")
            .define("useStepsScreen", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {
    }

    public static boolean useStepsScreen() {
        return !SPEC.isLoaded() || USE_STEPS_SCREEN.get();
    }
}
