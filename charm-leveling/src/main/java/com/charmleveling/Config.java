package com.charmleveling;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class Config {
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue PER_LEVEL = B
            .comment("How much stronger a ring or charm gets per level: 0.02 = +2% of its main number a level",
                     "(Bolt damage, Dash distance, a charm's bonus...). Mana costs and cooldowns don't change.")
            .defineInRange("powerPerLevel", 0.02, 0.0, 10.0);

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> PER_LEVEL_OVERRIDES = B
            .comment("Per effect, as \"effect=share\" (overrides powerPerLevel), e.g. dash=0.01.",
                     "Old item ids like manacharms:dash_ring=0.01 still work.")
            .defineListAllowEmpty("powerPerLevelOverrides",
                    List.of("dash=0.01"), o -> o instanceof String);

    public static final ForgeConfigSpec.IntValue USE_XP = B
            .comment("XP a ring gets each time it works (a dash, bolt, shockwave, seek or Last Stand).")
            .defineInRange("useXp", 1, 0, 100000);

    public static final ForgeConfigSpec.IntValue KILL_XP_FALLBACK = B
            .comment("XP every worn ring and charm gets for a kill, for mobs not in Weapon Leveling's mob_xp lists.")
            .defineInRange("killXpFallback", 1, 0, 100000);

    public static final ForgeConfigSpec SPEC = B.build();

    private Config() {}
}
