package com.baseshop;

import com.baseshop.core.Option;
import com.baseshop.core.Recipe;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

import java.util.*;
import java.util.function.Predicate;

/** Turns the server's recipes into the price engine's recipes. Types it can't price are counted, not read. */
final class RecipeReader {
    private RecipeReader() {}

    static List<Recipe> read(RecipeManager rm, RegistryAccess ra, Map<String, Integer> ignoredOut) {
        List<Recipe> out = new ArrayList<>();
        for (net.minecraft.world.item.crafting.Recipe<?> r : rm.getRecipes()) {
            String type = String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(r.getType()));
            ItemStack result;
            try {
                result = r.getResultItem(ra);
            } catch (RuntimeException e) {
                result = ItemStack.EMPTY;
            }
            List<List<Option>> slots = null;
            if (!r.isSpecial() && !result.isEmpty()) {
                try {
                    if (r instanceof CraftingRecipe || r instanceof AbstractCookingRecipe || r instanceof StonecutterRecipe)
                        slots = slots(r.getIngredients());
                    else if (r instanceof SmithingTransformRecipe s)
                        slots = List.of(matching(s::isTemplateIngredient), matching(s::isBaseIngredient),
                                matching(s::isAdditionIngredient));
                } catch (RuntimeException e) {   // a mod's recipe that can't list its ingredients
                    ignoredOut.merge(type + " (broke while reading: " + r.getClass().getSimpleName() + ")", 1, Integer::sum);
                    continue;
                }
            }
            if (slots == null) {
                String key = r.isSpecial() ? type + " (special: " + BuiltInRegistries.RECIPE_SERIALIZER.getKey(r.getSerializer()) + ")"
                        : result.isEmpty() ? type + " (no fixed result)" : type + " (" + r.getClass().getSimpleName() + ")";
                ignoredOut.merge(key, 1, Integer::sum);
                continue;
            }
            out.add(new Recipe(r.getId().toString(), type, slots, id(result.getItem()), result.getCount()));
        }
        return out;
    }

    private static List<List<Option>> slots(List<Ingredient> ingredients) {
        List<List<Option>> slots = new ArrayList<>();
        for (Ingredient ing : ingredients) {
            if (ing.isEmpty()) continue;
            Map<String, Option> opts = new LinkedHashMap<>();
            for (ItemStack s : ing.getItems()) {
                if (s.isEmpty()) continue;
                ItemStack rem = s.getCraftingRemainingItem();
                opts.putIfAbsent(id(s.getItem()), new Option(id(s.getItem()), rem.isEmpty() ? null : id(rem.getItem())));
            }
            slots.add(new ArrayList<>(opts.values()));
        }
        return slots;
    }

    /** Smithing ingredients are private fields; ask the recipe about every item instead. */
    private static List<Option> matching(Predicate<ItemStack> test) {
        List<Option> opts = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack s = new ItemStack(item);
            if (!s.isEmpty() && test.test(s)) opts.add(new Option(id(item), null));
        }
        return opts;
    }

    static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
