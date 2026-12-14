package com.endlessgenerationmap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.Map;

/**
 * Adds a seeker's circlet to some chests: {@code chances} maps a loot table to the chance (0 to 1) that a chest rolled
 * from it gets one (data/endlessgenerationmap/loot_modifiers/seekers_circlet.json; a datapack can replace it).
 */
public final class CircletLoot extends LootModifier {
    public static final Codec<CircletLoot> CODEC = RecordCodecBuilder.create(i -> codecStart(i)
            .and(Codec.unboundedMap(Codec.STRING, Codec.FLOAT).fieldOf("chances").forGetter(m -> m.chances))
            .apply(i, CircletLoot::new));

    private final Map<String, Float> chances;

    public CircletLoot(LootItemCondition[] conditions, Map<String, Float> chances) {
        super(conditions);
        this.chances = chances;
    }

    /** Whether a chest from {@code table} gets one, for a {@code roll} between 0 and 1. */
    public static boolean drops(String table, Map<String, Float> chances, double roll) {
        if (table == null) return false;
        Float chance = chances.get(table);
        return chance != null && (float) roll < chance;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        if (drops(String.valueOf(ctx.getQueriedLootTableId()), chances, ctx.getRandom().nextDouble()))
            loot.add(new ItemStack(EndlessGenerationMap.SEEKERS_CIRCLET.get()));
        return loot;
    }

    @Override public Codec<? extends IGlobalLootModifier> codec() { return CODEC; }
}
