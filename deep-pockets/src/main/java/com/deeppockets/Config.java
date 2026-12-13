package com.deeppockets;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** config/deeppockets-common.toml */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SAFE_LOOT_TABLES;
    public static final ForgeConfigSpec.ConfigValue<String> SORT_MODE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GROUP_ORDER;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        SAFE_LOOT_TABLES = b.comment("Loot tables whose chests give Safe items even during a run (rewards you've earned).")
                .defineListAllowEmpty(List.of("safeLootTables"), () -> List.of("exampledungeon:chests/challenge"), o -> o instanceof String);
        SORT_MODE = b.comment("How Safe and Temporary are sorted:",
                        "KIND = by kind (see groupOrder), then A to Z, then most worn first",
                        "NAME = A to Z, then most worn first",
                        "COUNT = biggest stacks first, then A to Z",
                        "OFF = not sorted (new items go at the end)")
                .define("sortMode", "KIND", o -> o instanceof String);
        GROUP_ORDER = b.comment("The order of the kinds for sortMode KIND. Kinds: WEAPON, ARMOUR, TOOL, AMMO, FOOD, POTION, CHARM, MATERIAL, BLOCK, OTHER.",
                        "Any kind left out goes at the end, in this default order.")
                .defineListAllowEmpty(List.of("groupOrder"),
                        () -> java.util.Arrays.stream(com.deeppockets.core.SortOrder.Group.values()).map(Enum::name).toList(),
                        o -> o instanceof String);
        SPEC = b.build();
    }

    private Config() {}

    /** The sort settings from the config (defaults before the config is loaded). */
    public static com.deeppockets.core.SortOrder.Settings sort() {
        if (!SPEC.isLoaded()) return com.deeppockets.core.SortOrder.Settings.DEFAULT;
        return com.deeppockets.core.SortOrder.Settings.parse(SORT_MODE.get(), GROUP_ORDER.get());
    }
}
