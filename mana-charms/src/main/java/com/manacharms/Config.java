package com.manacharms;

import net.minecraftforge.common.ForgeConfigSpec;

/** serverconfig/manacharms-server.toml (per world; put a copy in defaultconfigs for new worlds). */
public final class Config {
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    static { B.comment("Dash Ring: press Dash (C) to dash where you're moving").push("dash"); }
    public static final ForgeConfigSpec.DoubleValue DASH_COST = B
            .comment("Mana one dash costs.")
            .defineInRange("dashCost", 25.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue DASH_COOLDOWN = B
            .comment("Ticks between dashes (20 ticks = 1 second).")
            .defineInRange("dashCooldownTicks", 10, 0, 1200);
    public static final ForgeConfigSpec.DoubleValue DASH_STRENGTH = B
            .comment("How hard a dash pushes you, in blocks per tick. 1.5 is about 5-6 blocks on the ground.")
            .defineInRange("dashStrength", 1.5, 0.1, 10.0);
    public static final ForgeConfigSpec.DoubleValue DASH_LIFT = B
            .comment("Small upward push when dashing from the ground, so the dash isn't eaten by ground friction.")
            .defineInRange("dashLift", 0.15, 0.0, 2.0);
    public static final ForgeConfigSpec.BooleanValue DASH_IN_AIR = B
            .comment("If false, you can only dash while on the ground.")
            .define("dashInAir", true);
    public static final ForgeConfigSpec.IntValue DASH_INVULNERABLE = B
            .comment("Ticks of invulnerability after a dash (0 = none).")
            .defineInRange("dashInvulnerableTicks", 0, 0, 100);
    static { B.pop(); }

    static { B.comment("Shockwave Ring: press Shockwave (V) to knock back everything around you").push("shockwave"); }
    public static final ForgeConfigSpec.DoubleValue SHOCKWAVE_COST = B
            .comment("Mana per shockwave.")
            .defineInRange("shockwaveCost", 40.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue SHOCKWAVE_COOLDOWN = B
            .comment("Ticks between shockwaves.")
            .defineInRange("shockwaveCooldownTicks", 60, 0, 12000);
    public static final ForgeConfigSpec.DoubleValue SHOCKWAVE_RADIUS = B
            .comment("Radius in blocks.")
            .defineInRange("shockwaveRadius", 5.0, 1.0, 32.0);
    public static final ForgeConfigSpec.DoubleValue SHOCKWAVE_STRENGTH = B
            .comment("Knockback strength (a Knockback II sword hit is about 1.0).")
            .defineInRange("shockwaveStrength", 1.0, 0.0, 10.0);
    public static final ForgeConfigSpec.DoubleValue SHOCKWAVE_DAMAGE = B
            .comment("Damage to each mob hit (2 = one heart). 0 = knockback only.")
            .defineInRange("shockwaveDamage", 4.0, 0.0, 1000.0);
    static { B.pop(); }

    static { B.comment("Bloodthirst Ring: kills give you mana").push("bloodthirst"); }
    public static final ForgeConfigSpec.DoubleValue BLOODTHIRST_MANA = B
            .comment("Mana gained per kill.")
            .defineInRange("bloodthirstMana", 10.0, 0.0, 100000.0);
    static { B.pop(); }

    static { B.comment("Seeker Ring: press Seek (Z) to see nearby mobs and chests through walls").push("seeker"); }
    public static final ForgeConfigSpec.DoubleValue SEEKER_COST = B
            .comment("Mana per use.")
            .defineInRange("seekerCost", 30.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue SEEKER_COOLDOWN = B
            .comment("Ticks between uses.")
            .defineInRange("seekerCooldownTicks", 200, 0, 12000);
    public static final ForgeConfigSpec.DoubleValue SEEKER_RADIUS = B
            .comment("Radius in blocks.")
            .defineInRange("seekerRadius", 12.0, 1.0, 64.0);
    public static final ForgeConfigSpec.IntValue SEEKER_DURATION = B
            .comment("How long things stay outlined, in ticks.")
            .defineInRange("seekerDurationTicks", 160, 20, 6000);
    public static final ForgeConfigSpec.BooleanValue SEEKER_CONTAINERS = B
            .comment("Also outline chests, barrels and other loot containers.")
            .define("seekerContainers", true);
    static { B.pop(); }

    static { B.comment("Mending Ring: slowly repairs the item in your main hand, using mana").push("mending"); }
    public static final ForgeConfigSpec.IntValue MENDING_RATE = B
            .comment("Durability repaired per second.")
            .defineInRange("mendingPointsPerSecond", 2, 1, 1000);
    public static final ForgeConfigSpec.DoubleValue MENDING_COST = B
            .comment("Mana per durability point.")
            .defineInRange("mendingManaPerPoint", 1.0, 0.0, 1000.0);
    public static final ForgeConfigSpec.DoubleValue MENDING_MIN_MANA = B
            .comment("Only repairs while your mana is above this fraction of max (0.5 = half), so it doesn't eat the",
                    "mana you need for other charms.")
            .defineInRange("mendingMinManaFraction", 0.5, 0.0, 1.0);
    static { B.pop(); }

    static { B.comment("Passive charms").push("passive"); }
    public static final ForgeConfigSpec.DoubleValue CRYSTAL_MANA = B
            .comment("Mana Crystal: extra max mana.")
            .defineInRange("manaCrystalMaxMana", 50.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.DoubleValue FLOWING_REGEN = B
            .comment("Flowing Charm: extra mana regeneration, as a fraction (0.5 = +50%).")
            .defineInRange("flowingRegenBonus", 0.5, 0.0, 100.0);
    public static final ForgeConfigSpec.DoubleValue GLASS_MANA = B
            .comment("Glass Charm: max mana multiplier (2 = double).")
            .defineInRange("glassManaMultiplier", 2.0, 1.0, 100.0);
    public static final ForgeConfigSpec.DoubleValue GLASS_HEALTH = B
            .comment("Glass Charm: max health multiplier (0.5 = half).")
            .defineInRange("glassHealthMultiplier", 0.5, 0.05, 1.0);
    static { B.pop(); }

    static { B.comment("Strength Charm").push("strength"); }
    public static final ForgeConfigSpec.DoubleValue STRENGTH_DAMAGE = B
            .comment("Extra attack damage (2 = one heart).")
            .defineInRange("strengthDamage", 2.0, 0.0, 1000.0);
    static { B.pop(); }

    static { B.comment("Vitality Charm").push("vitality"); }
    public static final ForgeConfigSpec.DoubleValue VITALITY_HEALTH = B
            .comment("Extra max health (2 = one heart).")
            .defineInRange("vitalityHealth", 4.0, 0.0, 1000.0);
    static { B.pop(); }

    static { B.comment("Guardian Charm").push("guardian"); }
    public static final ForgeConfigSpec.DoubleValue GUARDIAN_ARMOR = B
            .comment("Extra armour points.")
            .defineInRange("guardianArmor", 3.0, 0.0, 30.0);
    public static final ForgeConfigSpec.DoubleValue GUARDIAN_TOUGHNESS = B
            .comment("Extra armour toughness.")
            .defineInRange("guardianToughness", 1.0, 0.0, 20.0);
    static { B.pop(); }

    static { B.comment("Marksman Charm").push("marksman"); }
    public static final ForgeConfigSpec.DoubleValue MARKSMAN_BONUS = B
            .comment("Extra damage for anything you shoot or throw (arrows, tridents, thrown weapons), as a fraction (0.25 = +25%).")
            .defineInRange("marksmanBonus", 0.25, 0.0, 10.0);
    static { B.pop(); }

    static { B.comment("Berserker Charm: more damage, less health").push("berserker"); }
    public static final ForgeConfigSpec.DoubleValue BERSERKER_DAMAGE = B
            .comment("Extra attack damage, as a fraction of your attack damage, weapon included (0.4 = +40%).")
            .defineInRange("berserkerDamage", 0.4, 0.0, 10.0);
    public static final ForgeConfigSpec.DoubleValue BERSERKER_HEALTH = B
            .comment("Max health taken away (2 = one heart).")
            .defineInRange("berserkerHealthLoss", 4.0, 0.0, 18.0);
    static { B.pop(); }

    static { B.comment("Ember Ring: your melee hits set mobs on fire").push("ember"); }
    public static final ForgeConfigSpec.DoubleValue EMBER_COST = B
            .comment("Mana per hit.")
            .defineInRange("emberCost", 4.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue EMBER_SECONDS = B
            .comment("Seconds the mob burns.")
            .defineInRange("emberSeconds", 4, 1, 60);
    static { B.pop(); }

    static { B.comment("Frost Ring: your melee hits slow mobs").push("frost"); }
    public static final ForgeConfigSpec.DoubleValue FROST_COST = B
            .comment("Mana per hit.")
            .defineInRange("frostCost", 4.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue FROST_TICKS = B
            .comment("Ticks of Slowness (20 = 1 second).")
            .defineInRange("frostTicks", 60, 1, 1200);
    public static final ForgeConfigSpec.IntValue FROST_LEVEL = B
            .comment("Slowness level (2 = Slowness II).")
            .defineInRange("frostLevel", 2, 1, 10);
    static { B.pop(); }

    static { B.comment("Vampire Ring: your melee hits heal you").push("vampire"); }
    public static final ForgeConfigSpec.DoubleValue VAMPIRE_COST = B
            .comment("Mana per hit.")
            .defineInRange("vampireCost", 3.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.DoubleValue VAMPIRE_FRACTION = B
            .comment("Share of the damage dealt that you get back as health (0.15 = 15%).")
            .defineInRange("vampireFraction", 0.15, 0.0, 10.0);
    static { B.pop(); }

    static { B.comment("Thorns Ring: mobs that hit you get hurt back").push("thorns"); }
    public static final ForgeConfigSpec.DoubleValue THORNS_COST = B
            .comment("Mana each time it hits back.")
            .defineInRange("thornsCost", 5.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.DoubleValue THORNS_DAMAGE = B
            .comment("Damage dealt back (2 = one heart).")
            .defineInRange("thornsDamage", 3.0, 0.0, 1000.0);
    static { B.pop(); }

    static { B.comment("Last Stand Ring: at low health, a burst of Resistance and Regeneration").push("laststand"); }
    public static final ForgeConfigSpec.DoubleValue LAST_STAND_COST = B
            .comment("Mana each time it triggers.")
            .defineInRange("lastStandCost", 40.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.DoubleValue LAST_STAND_THRESHOLD = B
            .comment("Triggers when a hit leaves you below this share of your max health (0.3 = 30%).")
            .defineInRange("lastStandThreshold", 0.3, 0.01, 1.0);
    public static final ForgeConfigSpec.IntValue LAST_STAND_TICKS = B
            .comment("Ticks the effects last.")
            .defineInRange("lastStandTicks", 100, 1, 6000);
    public static final ForgeConfigSpec.IntValue LAST_STAND_LEVEL = B
            .comment("Level of Resistance and Regeneration (2 = II).")
            .defineInRange("lastStandLevel", 2, 1, 5);
    public static final ForgeConfigSpec.IntValue LAST_STAND_COOLDOWN = B
            .comment("Ticks before it can trigger again.")
            .defineInRange("lastStandCooldownTicks", 600, 0, 72000);
    static { B.pop(); }

    static { B.comment("Bolt Ring: press Bolt (X) to shoot a magic bolt straight ahead").push("bolt"); }
    public static final ForgeConfigSpec.DoubleValue BOLT_COST = B
            .comment("Mana per bolt.")
            .defineInRange("boltCost", 30.0, 0.0, 100000.0);
    public static final ForgeConfigSpec.IntValue BOLT_COOLDOWN = B
            .comment("Ticks between bolts.")
            .defineInRange("boltCooldownTicks", 60, 0, 12000);
    public static final ForgeConfigSpec.DoubleValue BOLT_DAMAGE = B
            .comment("Damage to the first mob hit (2 = one heart).")
            .defineInRange("boltDamage", 6.0, 0.0, 1000.0);
    public static final ForgeConfigSpec.DoubleValue BOLT_RANGE = B
            .comment("How far the bolt flies, in blocks.")
            .defineInRange("boltRange", 24.0, 1.0, 128.0);
    static { B.pop(); }

    static { B.comment("Modular rings and charms (built at Truly Modular's workbench)").push("modular"); }
    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> STONES = B
            .comment("Which stone gives which effect, as effect=item. The item's Truly Modular material is the stone.",
                    "Effects: " + java.util.Arrays.stream(Effect.values()).map(Effect::id)
                            .collect(java.util.stream.Collectors.joining(", ")))
            .defineList("stones", java.util.Arrays.stream(Effect.values()).map(e -> e.id() + "=" + e.defaultStone()).toList(),
                    o -> o instanceof String);
    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> BAND_BONUS = B
            .comment("How much stronger a band or necklace material makes the effect, as material=bonus (0.2 = +20%).",
                    "Mana costs, cooldowns and downsides (Glass, Berserker) never change.")
            .defineList("bandBonus", java.util.List.of("copper=0.0", "iron=0.1", "gold=0.2", "diamond=0.35", "netherite=0.5"),
                    o -> o instanceof String);
    static { B.pop(); }

    public static final ForgeConfigSpec SPEC = B.build();

    private Config() {}

    /** The value, or its default before a world's server config is loaded (e.g. tooltips on the title screen). */
    public static double v(ForgeConfigSpec.DoubleValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static int v(ForgeConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }
}
