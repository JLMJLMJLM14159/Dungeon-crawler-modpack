package com.manacharms;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;
import smartin.miapi.modules.ItemModule;
import smartin.miapi.modules.material.Material;
import smartin.miapi.modules.material.MaterialProperty;

import java.util.List;
import java.util.Map;

/**
 * Reads and makes modular rings and charms. A ring is a band module (its material = the band) holding a stone module
 * in slot 0 (its material = the stone); a charm is a necklace holding a stone.
 */
public final class ModularCharms {
    public static final String RING_BAND = "manacharms_ring_band";
    public static final String RING_STONE = "manacharms_ring_stone";
    public static final String CHARM_NECKLACE = "manacharms_charm_necklace";
    public static final String CHARM_STONE = "manacharms_charm_stone";

    private ModularCharms() {}

    // Parsed config, re-parsed only when the config's list object changes (a config reload).
    private static List<? extends String> stonesRaw;
    private static Map<String, Effect> stones = Map.of();
    private static List<? extends String> bandsRaw;
    private static Map<String, Double> bands = Map.of();

    private static List<? extends String> raw(ForgeConfigSpec.ConfigValue<List<? extends String>> value) {
        return Config.SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    static synchronized Map<String, Effect> stones() {
        List<? extends String> now = raw(Config.STONES);
        if (now != stonesRaw) {
            stones = ModularRules.parseStones(List.copyOf(now));
            stonesRaw = now;
        }
        return stones;
    }

    static synchronized Map<String, Double> bands() {
        List<? extends String> now = raw(Config.BAND_BONUS);
        if (now != bandsRaw) {
            bands = ModularRules.parseBands(List.copyOf(now));
            bandsRaw = now;
        }
        return bands;
    }

    /** The effect of a ring or charm (modular or old), or null: no stone, a stone that isn't in the config, not a charm. */
    @Nullable
    public static Effect effect(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof ModularCharmItem modular) {
            ItemModule.ModuleInstance stone = stone(stack);
            if (stone == null) return null;
            Material material = MaterialProperty.getMaterial(stone);
            if (material == null) return null;
            // The stone's material is whichever material the configured stone item belongs to (an amethyst block
            // is still amethyst). Data-driven materials have no Ingredient, so ask each material about the item.
            for (Map.Entry<String, Effect> entry : stones().entrySet()) {
                if (entry.getValue().ring() != modular.ring()) continue;
                Item item = item(entry.getKey());
                if (item != null && material.getValueOfItem(new ItemStack(item)) > 0) return entry.getValue();
            }
            return null;
        }
        return Effect.byLegacyItem(id(stack.getItem()));
    }

    /** The band's (or necklace's) material key, e.g. "gold", or null for an old item or a broken stack. */
    @Nullable
    public static String bandMaterial(ItemStack stack) {
        if (!(stack.getItem() instanceof ModularCharmItem)) return null;
        ItemModule.ModuleInstance root = root(stack);
        Material material = root == null ? null : MaterialProperty.getMaterial(root);
        return material == null ? null : material.getKey();
    }

    /** The band's power bonus (0.2 = +20%). Old items count as an iron band. */
    public static double bandBonus(ItemStack stack) {
        if (stack.getItem() instanceof ModularCharmItem) return ModularRules.bandBonus(bands(), bandMaterial(stack));
        return effect(stack) != null ? ModularRules.bandBonus(bands(), "iron") : 0;
    }

    /** True if the stack is a modular ring or charm with nothing in its stone slot. */
    public static boolean missingStone(ItemStack stack) {
        return stack.getItem() instanceof ModularCharmItem && stone(stack) == null;
    }

    /**
     * A new modular ring or charm with {@code effect}'s configured stone and a band of {@code bandMaterial} (a Truly
     * Modular material key such as "iron"). Falls back to the effect's default stone if the config names none.
     */
    public static ItemStack make(Effect effect, String bandMaterial) {
        boolean ring = effect.ring();
        ItemModule base = ItemModule.moduleRegistry.get(ring ? RING_BAND : CHARM_NECKLACE);
        ItemModule stoneModule = ItemModule.moduleRegistry.get(ring ? RING_STONE : CHARM_STONE);
        ItemStack stack = new ItemStack(ring ? ManaCharms.RING.get() : ManaCharms.CHARM.get());
        if (base == null || stoneModule == null) return stack;

        ItemModule.ModuleInstance root = new ItemModule.ModuleInstance(base);
        MaterialProperty.setMaterial(root, bandMaterial);
        ItemModule.ModuleInstance stone = new ItemModule.ModuleInstance(stoneModule);
        stone.parent = root;
        Material stoneMaterial = MaterialProperty.getMaterialFromIngredient(new ItemStack(stoneItem(effect)));
        if (stoneMaterial != null) MaterialProperty.setMaterial(stone, stoneMaterial.getKey());
        root.subModules.put(0, stone);
        root.writeToItem(stack);
        return stack;
    }

    private static Item stoneItem(Effect effect) {
        for (Map.Entry<String, Effect> e : stones().entrySet()) {
            Item item = e.getValue() == effect ? item(e.getKey()) : null;
            if (item != null) return item;
        }
        Item fallback = item(effect.defaultStone());
        return fallback != null ? fallback : net.minecraft.world.item.Items.AIR;
    }

    /** The item with this id, or null if there is none (a config typo). */
    @Nullable
    private static Item item(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) return null;
        return BuiltInRegistries.ITEM.get(key);
    }

    @Nullable
    private static ItemModule.ModuleInstance root(ItemStack stack) {
        try {
            ItemModule.ModuleInstance root = ItemModule.getModules(stack);
            return root == null || root.module == null || root.module.isEmpty() ? null : root;
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nullable
    private static ItemModule.ModuleInstance stone(ItemStack stack) {
        ItemModule.ModuleInstance root = root(stack);
        if (root == null) return null;
        ItemModule.ModuleInstance stone = root.subModules.get(0);
        return stone == null || stone.module == null || stone.module.isEmpty() ? null : stone;
    }

    private static String id(Item item) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        return key == null ? "" : key.toString();
    }
}
