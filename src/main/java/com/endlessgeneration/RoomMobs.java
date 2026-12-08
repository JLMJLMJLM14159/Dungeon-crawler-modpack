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

    static void setUp(ServerLevel level, Mob mob, int depth, RandomSource random) {
        CompoundTag data = mob.getPersistentData();
        if (!data.contains(KEY, Tag.TAG_COMPOUND)) return;
        CompoundTag settings = data.getCompound(KEY);
        data.remove(KEY);

        float chance = settings.contains("chance") ? settings.getFloat("chance") : 1f;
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
