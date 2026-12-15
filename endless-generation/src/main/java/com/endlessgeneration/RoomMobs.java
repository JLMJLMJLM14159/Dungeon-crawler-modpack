package com.endlessgeneration;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Mobs saved inside a room. A mob can carry settings in its Forge data, under "endlessgeneration":
 * <pre>
 * {ForgeData:{endlessgeneration:{chance:0.6f, min_depth:2, equipment:"mypack:equipment/weapons", drop_chance:0.25f}}}
 * </pre>
 * <ul>
 *   <li>chance: how likely the mob is to be there at all (default 1).</li>
 *   <li>min_depth: the mob is only there when the room is at least this many rooms from the start (default 0).</li>
 *   <li>equipment: a loot table rolled once when the room is built. Each item goes in the slot it belongs in
 *       (armour on the body, anything else in the main hand, then the off hand).</li>
 *   <li>drop_chance: how likely each of those items is to drop when the player kills the mob (default 0.25).
 *       Like vanilla, a dropped item comes out damaged.</li>
 * </ul>
 * The settings are removed once used, so they only apply when the room is built.
 */
final class RoomMobs {
    static final String KEY = EndlessGeneration.MOD_ID;

    private RoomMobs() {}

    static void setUp(ServerLevel level, Mob mob, int depth, Run run, RandomSource random) {
        applySettings(level, mob, depth, random, run.difficultyPlayers());
        if (mob.isRemoved()) return;
        tag(mob, run);
        scale(mob, run.floor);
    }

    private static final java.util.UUID PARTY_HEALTH_ID = java.util.UUID.fromString("e6b4c2d8-3f1a-4b7e-9c5d-2a8f6e1b4d44");

    /**
     * Marks the mob as belonging to the run's current floor, and scales it for the party's size: health now
     * (config soloHealth / healthPerExtraPlayer, kept by {@link #makeBoss}), damage when it hits (see
     * {@link #partyDamage}).
     */
    static void tag(Mob mob, Run run) {
        CompoundTag data = mob.getPersistentData();
        data.putInt(EndlessGeneration.MOB_FLOOR, run.floor);
        data.putLong(EndlessGeneration.MOB_RUN, run.seed);
        int players = run.difficultyPlayers();
        data.putInt(EndlessGeneration.MOB_PLAYERS, players);
        var health = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(PARTY_HEALTH_ID);
            health.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(PARTY_HEALTH_ID,
                    "Dungeon party size health",
                    PartyScaling.health(players, Config.SOLO_HEALTH.get(), Config.HEALTH_PER_EXTRA_PLAYER.get()) - 1,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
            mob.setHealth(mob.getMaxHealth());
        }
        overCap(mob);
    }

    /**
     * Records how much less damage the mob takes because its max health hit Minecraft's cap (a 4-player boss on a deep
     * floor): see {@link PartyScaling#damageTaken} and DungeonEvents.onDungeonMobHurts.
     */
    static void overCap(Mob mob) {
        var health = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (health == null) return;
        double cap = net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH instanceof
                net.minecraft.world.entity.ai.attributes.RangedAttribute r ? r.getMaxValue() : Double.MAX_VALUE;
        java.util.function.Function<net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation, double[]> amounts =
                op -> health.getModifiers(op).stream().mapToDouble(net.minecraft.world.entity.ai.attributes.AttributeModifier::getAmount).toArray();
        double intended = PartyScaling.uncapped(health.getBaseValue(),
                amounts.apply(net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION),
                amounts.apply(net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_BASE),
                amounts.apply(net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
        double taken = PartyScaling.damageTaken(intended, cap);
        if (taken < 1) mob.getPersistentData().putDouble(EndlessGeneration.MOB_DAMAGE_TAKEN, taken);
        else mob.getPersistentData().remove(EndlessGeneration.MOB_DAMAGE_TAKEN);
    }

    /** The damage multiplier for a hit caused by a dungeon mob; 1 for anything else. */
    static double partyDamage(net.minecraft.world.entity.Entity attacker) {
        if (attacker == null) return 1;
        CompoundTag data = attacker.getPersistentData();
        if (!data.contains(EndlessGeneration.MOB_PLAYERS)) return 1;
        return PartyScaling.damage(data.getInt(EndlessGeneration.MOB_PLAYERS), Config.SOLO_DAMAGE.get(), Config.DAMAGE_PER_EXTRA_PLAYER.get());
    }

    private static final java.util.UUID HEALTH_ID = java.util.UUID.fromString("5d0e3c1e-6f0e-4a4b-9a57-3f1d6c0b7a11");
    private static final java.util.UUID DAMAGE_ID = java.util.UUID.fromString("8b2f9d47-1c3a-4e2e-8d61-0a9e4f5c2b22");

    /** Mobs get tougher the deeper the floor: config mobHealthPerFloor / mobDamagePerFloor. */
    static void scale(Mob mob, int floor) {
        if (floor <= 1) return;
        addMultiplier(mob, net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, HEALTH_ID, "Dungeon floor health",
                Config.HEALTH_PER_FLOOR.get() * (floor - 1));
        addMultiplier(mob, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, DAMAGE_ID, "Dungeon floor damage",
                Config.DAMAGE_PER_FLOOR.get() * (floor - 1));
        mob.setHealth(mob.getMaxHealth());
        overCap(mob);
    }

    private static final java.util.UUID BOSS_HEALTH_ID = java.util.UUID.fromString("c3a71e52-0b9d-4f6e-a2c8-5e1d7b9f3a33");

    /**
     * Makes the mob one of its floor's bosses: no per-floor mob scaling, instead health times
     * {@link BossScaling#health} (config bossHealth*), full health, and the boss mark that scales its damage.
     */
    static void makeBoss(Mob mob, int floor) {
        for (var attribute : java.util.List.of(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) {
            var instance = mob.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(HEALTH_ID);
                instance.removeModifier(DAMAGE_ID);
            }
        }
        var health = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(BOSS_HEALTH_ID);
            health.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(BOSS_HEALTH_ID,
                    "Dungeon boss health", BossScaling.health(floor, Config.BOSS_HEALTH_FLOOR1.get(), Config.BOSS_HEALTH_PER_FLOOR.get()) - 1,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        mob.setHealth(mob.getMaxHealth());
        overCap(mob);
        mob.getPersistentData().putBoolean(EndlessGeneration.MOB_BOSS, true);
    }

    private static void addMultiplier(Mob mob, net.minecraft.world.entity.ai.attributes.Attribute attribute, java.util.UUID id,
                                      String name, double amount) {
        var instance = mob.getAttribute(attribute);
        if (instance == null || amount <= 0) return;
        instance.removeModifier(id);
        instance.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, name, amount,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_BASE));
    }

    private static void applySettings(ServerLevel level, Mob mob, int depth, RandomSource random, int players) {
        CompoundTag data = mob.getPersistentData();
        if (!data.contains(KEY, Tag.TAG_COMPOUND)) return;
        CompoundTag settings = data.getCompound(KEY);
        data.remove(KEY);

        float chance = PartyScaling.chance(settings.contains("chance") ? settings.getFloat("chance") : 1f, players,
                Config.MOB_CHANCE_PER_EXTRA_PLAYER.get());
        if (depth < settings.getInt("min_depth") || random.nextFloat() >= chance) {
            mob.discard();
            return;
        }
        String table = settings.getString("equipment");
        if (table.isEmpty()) return;
        ResourceLocation id = ResourceLocation.tryParse(table);
        LootTable loot = id == null ? LootTable.EMPTY : level.getServer().getLootData().getLootTable(id);
        if (loot == LootTable.EMPTY) {
            EndlessGeneration.LOGGER.warn("Room mob {}: equipment loot table '{}' not found", mob.getType(), table);
            return;
        }
        float dropChance = settings.contains("drop_chance") ? settings.getFloat("drop_chance") : 0.25f;
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, mob.position())
                .withParameter(LootContextParams.THIS_ENTITY, mob)
                .create(LootContextParamSets.CHEST);
        for (ItemStack stack : loot.getRandomItems(params)) {
            EquipmentSlot slot = Mob.getEquipmentSlotForItem(stack);
            if (slot == EquipmentSlot.MAINHAND && !mob.getItemBySlot(slot).isEmpty()) slot = EquipmentSlot.OFFHAND;
            if (!mob.getItemBySlot(slot).isEmpty()) continue;
            mob.setItemSlot(slot, stack);
            mob.setDropChance(slot, dropChance);
        }
    }
}
