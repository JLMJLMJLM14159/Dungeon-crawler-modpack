package com.deeppockets;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** config/deeppockets-common.toml */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SAFE_LOOT_TABLES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        SAFE_LOOT_TABLES = b.comment("Loot tables whose chests give Safe items even during a run (rewards you've earned).")
                .defineListAllowEmpty(List.of("safeLootTables"), () -> List.of("exampledungeon:chests/challenge"), o -> o instanceof String);
        SPEC = b.build();
    }

    private Config() {}
}
