package com.endlessgeneration;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue KEEP_INVENTORY = BUILDER
            .comment("If true, players keep their items and XP when they die in the dungeon.")
            .define("keepInventoryOnDeath", true);

    public static final ForgeConfigSpec.IntValue CLEAR_ROOMS_PER_TICK = BUILDER
            .comment("How many rooms of a finished run are cleared per game tick (higher = faster cleanup, more lag).")
            .defineInRange("clearRoomsPerTick", 4, 1, 64);

    public static final ForgeConfigSpec.BooleanValue RETURN_TO_START_POINT = BUILDER
            .comment("Where /give-up sends you.",
                    "false: your bed or charged respawn anchor, or world spawn if you have none (default).",
                    "true: back to the exact spot where you started the run.")
            .define("returnToStartPoint", false);

    public static final ForgeConfigSpec.BooleanValue REFILL = BUILDER
            .comment("Refill health, hunger and mana (Mana Bar) when entering the dungeon, going down a floor and going home.")
            .define("refillBetweenFloors", true);

    // ------------------------------------------------------------------ floors

    public static final ForgeConfigSpec.IntValue FLOOR_SIZE = BUILDER
            .comment("Floors: each floor is a finite area with a boss room at one edge. Killing the boss opens the way down.",
                    "How far (in rooms, 16 blocks each) the boss room is from the floor's start room on floor 1.",
                    "The other three directions only go half as far.")
            .defineInRange("floorSize", 6, 2, 200);

    public static final ForgeConfigSpec.IntValue FLOOR_SIZE_PER_FLOOR = BUILDER
            .comment("How many rooms further away the boss is on each floor after the first.")
            .defineInRange("floorSizePerFloor", 2, 0, 50);

    public static final ForgeConfigSpec.IntValue FLOOR_SIZE_MAX = BUILDER
            .comment("The boss is never further away than this.")
            .defineInRange("floorSizeMax", 30, 2, 200);

    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> BOSS_MOBS = BUILDER
            .comment("Mobs spawned in the middle of the boss room when a player first walks in. Leave empty to use only",
                    "the mobs saved in the boss room itself.")
            .defineListAllowEmpty("bossMobs", java.util.List.of("minecraft:wither"), o -> o instanceof String);

    public static final ForgeConfigSpec.ConfigValue<String> EXIT_BLOCK = BUILDER
            .comment("Block that appears once the boss is dead, in the middle of the exit room built behind the boss room",
                    "(an exit_ room; without one, in the middle of the boss room). Standing on it takes you down to the next floor.")
            .define("exitBlock", "minecraft:crying_obsidian");

    public static final ForgeConfigSpec.DoubleValue HEALTH_PER_FLOOR = BUILDER
            .comment("Extra health for every dungeon mob (not bosses: see bossHealth*) per floor after the first. 0.25 = +25% on floor 2, +50% on floor 3...")
            .defineInRange("mobHealthPerFloor", 0.25, 0, 100);

    public static final ForgeConfigSpec.DoubleValue DAMAGE_PER_FLOOR = BUILDER
            .comment("Extra attack damage for every dungeon mob (not bosses: see bossDamage*) per floor after the first.")
            .defineInRange("mobDamagePerFloor", 0.15, 0, 100);

    public static final ForgeConfigSpec.DoubleValue BOSS_HEALTH_FLOOR1 = BUILDER
            .comment("Boss health on floor 1, as a share of its normal health. 0.35 = 35%.")
            .defineInRange("bossHealthFloor1", 0.35, 0, 100);

    public static final ForgeConfigSpec.DoubleValue BOSS_HEALTH_PER_FLOOR = BUILDER
            .comment("Boss health added per floor after the first, as a share of its normal health. 0.20 = +20% a floor.")
            .defineInRange("bossHealthPerFloor", 0.20, 0, 100);

    public static final ForgeConfigSpec.DoubleValue BOSS_DAMAGE_FLOOR1 = BUILDER
            .comment("Damage the boss deals on floor 1, as a share of its normal damage. 0.5 = half.")
            .defineInRange("bossDamageFloor1", 0.5, 0, 100);

    public static final ForgeConfigSpec.DoubleValue BOSS_DAMAGE_PER_FLOOR = BUILDER
            .comment("Boss damage added per floor after the first, as a share of its normal damage. 0.15 = +15% a floor.")
            .defineInRange("bossDamagePerFloor", 0.15, 0, 100);

    // ------------------------------------------------------------------ party size
    public static final ForgeConfigSpec.DoubleValue SOLO_HEALTH = BUILDER
            .comment("Party size: dungeon mob and boss health for one player, as a share (on top of the floor scaling).",
                    "0.75 = a quarter less. Every member counts, downed or dead ones too.")
            .defineInRange("soloHealth", 0.75, 0.01, 100);

    public static final ForgeConfigSpec.DoubleValue HEALTH_PER_EXTRA_PLAYER = BUILDER
            .comment("Health added for each player after the first. 0.35: 2 players 1.10, 3 players 1.45, 4 players 1.80.")
            .defineInRange("healthPerExtraPlayer", 0.35, 0, 100);

    public static final ForgeConfigSpec.DoubleValue SOLO_DAMAGE = BUILDER
            .comment("Damage dungeon mobs and bosses deal to one player, as a share (on top of the floor scaling).")
            .defineInRange("soloDamage", 0.75, 0.01, 100);

    public static final ForgeConfigSpec.DoubleValue DAMAGE_PER_EXTRA_PLAYER = BUILDER
            .comment("Damage added for each player after the first. 0.10: 2 players 0.85, 3 players 0.95, 4 players 1.05.")
            .defineInRange("damagePerExtraPlayer", 0.10, 0, 100);

    public static final ForgeConfigSpec.DoubleValue MOB_CHANCE_PER_EXTRA_PLAYER = BUILDER
            .comment("A room mob that's only there some of the time is this much more likely per player after the first",
                    "(0.25: a 40% mob is 50% with 2 players, 60% with 3). Never above certain; always-there mobs don't change.")
            .defineInRange("mobChancePerExtraPlayer", 0.25, 0, 100);

    public static final ForgeConfigSpec.BooleanValue PROTECT_ROOMS = BUILDER
            .comment("If true, explosions and mobs (e.g. a wither) can't break blocks in the dungeon.")
            .define("protectRooms", true);

    public static final ForgeConfigSpec.BooleanValue LOCK_BOSS_ROOM = BUILDER
            .comment("If true, the boss room's way in is walled up as soon as the room is built, and a pad in front of it",
                     "(bossPadBlock) is the only way in; during the fight every doorway is walled up. If false, players walk",
                     "in through the doorway and it stays open.")
            .define("lockBossRoom", true);

    public static final ForgeConfigSpec.ConfigValue<String> BOSS_PAD_BLOCK = BUILDER
            .comment("With lockBossRoom on, the boss room's way in is walled up for good and a 2x2 pad of this block is laid",
                     "in front of it. Standing on the pad takes the party into the boss room.")
            .define("bossPadBlock", "minecraft:gilded_blackstone");

    public static final ForgeConfigSpec.IntValue PAD_WAIT_SECONDS = BUILDER
            .comment("The boss room's pad and the way down work at once when every player in the run stands on them, or after",
                     "this many seconds with half or more of them on.")
            .defineInRange("padWaitSeconds", 30, 0, 600);

    public static final ForgeConfigSpec.DoubleValue LUCK_PER_FLOOR = BUILDER
            .comment("Luck players get in the dungeon per floor after the first (floor 3 = +2 with 1.0). Loot table entries",
                     "with a \"quality\" get more (or, if negative, less) common with luck, in chests and from mobs you kill.")
            .defineInRange("lootLuckPerFloor", 1.0, 0, 100);

    public static final ForgeConfigSpec.BooleanValue PARTY_FRIENDLY_FIRE = BUILDER
            .comment("If false, members of the same party can't hurt each other: hits, arrows and other projectiles, magic and",
                     "anything else that comes from a party member. Players who aren't in the same party aren't affected.")
            .define("partyFriendlyFire", false);

    public static final ForgeConfigSpec.ConfigValue<String> CHALLENGE_START_BLOCK = BUILDER
            .comment("Challenge rooms (rooms named room_challenge* or loot_challenge*): stepping on this block, saved in the room, starts the waves.")
            .define("challengeStartBlock", "minecraft:polished_blackstone_pressure_plate");

    public static final ForgeConfigSpec.ConfigValue<String> CHALLENGE_REWARD_MARKER = BUILDER
            .comment("Challenge rooms: this block, saved in the room, becomes the reward chest once every wave is beaten.")
            .define("challengeRewardMarker", "minecraft:lodestone");

    public static final ForgeConfigSpec.ConfigValue<String> CHALLENGE_LOOT_TABLE = BUILDER
            .comment("Challenge rooms: loot table of the reward chest.")
            .define("challengeLootTable", "exampledungeon:chests/challenge");

    public static final ForgeConfigSpec.ConfigValue<String> CHALLENGE_CHEST_BLOCK = BUILDER
            .comment("Challenge rooms: the block the reward chest is, e.g. deeppockets:safe_chest (Safe loot, a copy for each",
                     "player). It gets the loot table above. A chest if the block doesn't exist.")
            .define("challengeChestBlock", "deeppockets:safe_chest");

    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends Integer>> CHALLENGE_WAVES = BUILDER
            .comment("Challenge rooms: how many mobs come in each wave, in order.")
            .defineListAllowEmpty("challengeWaves", java.util.List.of(3, 4, 5), o -> o instanceof Integer i && i > 0);

    public static final ForgeConfigSpec.IntValue CHALLENGE_LEAVE_DISTANCE = BUILDER
            .comment("Challenge rooms: if nobody in the run is this close to the start block, the challenge is abandoned",
                     "(the mobs stay) and can be started again.")
            .defineInRange("challengeLeaveDistance", 24, 4, 256);

    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> CHALLENGE_MOBS = BUILDER
            .comment("Challenge rooms: the mobs the waves are picked from, as \"mob@first floor\" (the floor it starts showing up on).")
            .defineListAllowEmpty("challengeMobs", java.util.List.of("minecraft:zombie@1", "minecraft:skeleton@1",
                    "minecraft:spider@1", "minecraft:husk@2", "minecraft:stray@2", "minecraft:wither_skeleton@3",
                    "minecraft:vindicator@3"), o -> o instanceof String);

    // ------------------------------------------------------------------ downed

    public static final ForgeConfigSpec.IntValue DOWNED_SECONDS = BUILDER
            .comment("Party runs: a hit that would kill you leaves you downed instead while a run-mate is still up. They",
                     "right-click you to revive you. After this many seconds you bleed out and die as before. 0 = off.")
            .defineInRange("downedSeconds", 30, 0, 600);

    public static final ForgeConfigSpec.DoubleValue REVIVE_HEALTH = BUILDER
            .comment("Health you're revived with (2 = one heart).")
            .defineInRange("reviveHealth", 6.0, 1.0, 1024.0);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {}
}
