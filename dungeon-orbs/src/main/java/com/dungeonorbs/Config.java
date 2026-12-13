package com.dungeonorbs;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** config/dungeonorbs-common.toml */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue HEALTH_CHANCE, MANA_CHANCE, BUFF_CHANCE, HEAL_AMOUNT, MANA_AMOUNT;
    public static final ForgeConfigSpec.IntValue BUFF_SECONDS, LIFETIME_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DIMENSIONS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        HEALTH_CHANCE = b.comment("Chance a mob killed by a player drops a health orb.").defineInRange("healthChance", 0.08, 0, 1);
        MANA_CHANCE = b.comment("Chance of a mana orb (only with Mana Bar installed).").defineInRange("manaChance", 0.06, 0, 1);
        BUFF_CHANCE = b.comment("Chance of a buff orb (Strength I or Speed I).").defineInRange("buffChance", 0.03, 0, 1);
        HEAL_AMOUNT = b.comment("Health a health orb gives back (2 = one heart).").defineInRange("healAmount", 6.0, 0, 1000);
        MANA_AMOUNT = b.comment("Mana a mana orb gives back.").defineInRange("manaAmount", 40.0, 0, 100000);
        BUFF_SECONDS = b.comment("How long a buff orb's effect lasts.").defineInRange("buffSeconds", 20, 1, 3600);
        LIFETIME_SECONDS = b.comment("Orbs nobody picks up vanish after this long.").defineInRange("lifetimeSeconds", 30, 1, 3600);
        DIMENSIONS = b.comment("Dimensions where mobs drop orbs.")
                .defineListAllowEmpty(List.of("dimensions"), () -> List.of("endlessgeneration:dungeon"), o -> o instanceof String);
        SPEC = b.build();
    }

    private Config() {}
}
