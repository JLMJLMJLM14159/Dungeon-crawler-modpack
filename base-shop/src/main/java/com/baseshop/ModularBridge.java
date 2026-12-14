package com.baseshop;

import com.baseshop.core.ModularPricing;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import smartin.miapi.modules.ItemModule;
import smartin.miapi.modules.material.AllowedMaterial;
import smartin.miapi.modules.material.Material;
import smartin.miapi.modules.material.MaterialProperty;

import java.util.*;

/** Truly Modular (Modular Item API) items: priced from their parts' materials. Only loaded when miapi is. */
final class ModularBridge {
    private static final Map<String, OptionalDouble> UNIT = new HashMap<>();

    private ModularBridge() {}

    static synchronized void clearCache() { UNIT.clear(); }

    static boolean isModular(ItemStack s) {
        try {
            ItemModule.ModuleInstance root = ItemModule.getModules(s);
            return root != null && root.module != ItemModule.empty;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Never throws: a part this can't read leaves the item without a price. */
    static OptionalDouble price(ItemStack s) {
        try {
            return priceOrThrow(s);
        } catch (RuntimeException e) {
            return OptionalDouble.empty();
        }
    }

    private static OptionalDouble priceOrThrow(ItemStack s) {
        List<ModularPricing.Part> parts = new ArrayList<>();
        Map<String, Material> materials = new HashMap<>();
        for (ItemModule.ModuleInstance inst : ItemModule.getModules(s).allSubModules()) {
            Material m = MaterialProperty.getMaterial(inst);
            double cost = AllowedMaterial.getMaterialCost(inst);
            if (m == null) { parts.add(new ModularPricing.Part(null, cost)); continue; }
            materials.put(m.getKey(), m);
            parts.add(new ModularPricing.Part(m.getKey(), cost));
        }
        return ModularPricing.price(parts, key -> unitPrice(materials.get(key)));
    }

    private static synchronized OptionalDouble unitPrice(Material m) {
        if (m == null) return OptionalDouble.empty();
        return UNIT.computeIfAbsent(m.getKey(), k -> {
            List<ModularPricing.MaterialItem> items = new ArrayList<>();
            Map<String, Double> prices = Prices.current().prices();
            Ingredient ing = m.getIngredient();
            if (ing != null) {
                for (ItemStack it : ing.getItems())
                    items.add(new ModularPricing.MaterialItem(RecipeReader.id(it.getItem()), m.getValueOfItem(it)));
            } else {
                // Materials defined by a tag or by code have no ingredient: ask about every priced item instead.
                for (String id : prices.keySet()) {
                    ItemStack it = new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(id)));
                    Material found = MaterialProperty.getMaterialFromIngredient(it);
                    if (found != null && found.getKey().equals(m.getKey()))
                        items.add(new ModularPricing.MaterialItem(id, m.getValueOfItem(it)));
                }
            }
            return ModularPricing.unitPrice(items, id -> prices.containsKey(id) ? OptionalDouble.of(prices.get(id)) : OptionalDouble.empty());
        });
    }
}
