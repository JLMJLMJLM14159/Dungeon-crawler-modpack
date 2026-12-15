package com.manacharms;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * What a ring or charm does. A modular ring or charm gets its effect from the material of its stone (config
 * {@code stones}); the old one-item-per-effect rings and charms ({@link #legacyItem()}) map to the same effects.
 */
public enum Effect {
    DASH(true, "dash_ring", "minecraft:feather"),
    SHOCKWAVE(true, "shockwave_ring", "minecraft:gunpowder"),
    SEEKER(true, "seeker_ring", "minecraft:lapis_lazuli"),
    BLOODTHIRST(true, "bloodthirst_ring", "minecraft:redstone"),
    MENDING(true, "mending_ring", "minecraft:emerald"),
    EMBER(true, "ember_ring", "minecraft:coal"),
    FROST(true, "frost_ring", "minecraft:quartz"),
    VAMPIRE(true, "vampire_ring", "minecraft:crying_obsidian"),
    THORNS(true, "thorns_ring", "minecraft:flint"),
    LAST_STAND(true, "last_stand_ring", "minecraft:nether_star"),
    BOLT(true, "bolt_ring", "minecraft:blaze_rod"),
    MANA_CRYSTAL(false, "mana_crystal", "minecraft:amethyst_shard"),
    FLOWING(false, "flowing_charm", "minecraft:magma_cream"),
    GLASS(false, "glass_charm", "minecraft:glass"),
    STRENGTH(false, "strength_charm", "minecraft:bone"),
    VITALITY(false, "vitality_charm", "minecraft:golden_apple"),
    GUARDIAN(false, "guardian_charm", "minecraft:leather"),
    MARKSMAN(false, "marksman_charm", "minecraft:string"),
    BERSERKER(false, "berserker_charm", "minecraft:netherite_scrap");

    private final boolean ring;
    private final String legacyPath;
    private final String defaultStone;

    Effect(boolean ring, String legacyPath, String defaultStone) {
        this.ring = ring;
        this.legacyPath = legacyPath;
        this.defaultStone = defaultStone;
    }

    /** Lower-case name, e.g. "last_stand". Used in config, commands and loot. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** True for rings (ring slot), false for charms (charm slot). */
    public boolean ring() {
        return ring;
    }

    /** The old item's path, e.g. "dash_ring". */
    public String legacyPath() {
        return legacyPath;
    }

    /** The old item's id, e.g. "manacharms:dash_ring". */
    public String legacyItem() {
        return ManaCharms.MOD_ID + ":" + legacyPath;
    }

    /** The stone item that gives this effect by default. */
    public String defaultStone() {
        return defaultStone;
    }

    @Nullable
    public static Effect byId(@Nullable String id) {
        if (id == null) return null;
        for (Effect e : values()) if (e.id().equals(id.trim().toLowerCase(Locale.ROOT))) return e;
        return null;
    }

    @Nullable
    public static Effect byLegacyItem(@Nullable String itemId) {
        if (itemId == null) return null;
        for (Effect e : values()) if (e.legacyItem().equals(itemId.trim())) return e;
        return null;
    }
}
