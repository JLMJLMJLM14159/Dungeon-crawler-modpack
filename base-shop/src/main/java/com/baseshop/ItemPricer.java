package com.baseshop;

import com.baseshop.core.EnchantPricing;
import com.baseshop.core.Money;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** What an actual item stack is worth. */
public final class ItemPricer {
    private static final boolean MIAPI = ModList.get().isLoaded("miapi");

    private ItemPricer() {}

    static void clearCaches() {
        if (MIAPI) ModularBridge.clearCache();
    }

    /** Price of one, before enchantments and wear. Empty when it has no price. */
    public static OptionalDouble basePrice(ItemStack s) {
        if (s.isEmpty()) return OptionalDouble.empty();
        // Items with a price of their own (from recipes) keep it, even though Truly Modular also sees vanilla tools
        // as modular. Only items without one (Truly Modular's own) are priced from their parts.
        Double p = Prices.current().prices().get(RecipeReader.id(s.getItem()));
        if (p != null) return OptionalDouble.of(p);
        if (MIAPI && ModularBridge.isModular(s)) return ModularBridge.price(s);
        return OptionalDouble.empty();
    }

    /** What its enchantments add (books included). */
    public static double enchantValue(ItemStack s) {
        List<EnchantPricing.Ench> list = new ArrayList<>();
        for (Map.Entry<Enchantment, Integer> e : EnchantmentHelper.getEnchantments(s).entrySet()) {
            Enchantment en = e.getKey();
            list.add(new EnchantPricing.Ench(String.valueOf(BuiltInRegistries.ENCHANTMENT.getKey(en)), e.getValue(),
                    EnchantPricing.Rarity.valueOf(en.getRarity().name()), en.isTreasureOnly(), en.isCurse()));
        }
        return EnchantPricing.value(list, Prices.enchantOverrides());
    }

    /** What selling one pays, in cents; -1 when it has no price. */
    public static long saleCentsEach(ItemStack s) {
        OptionalDouble p = basePrice(s);
        if (p.isEmpty()) return -1;
        int max = s.isDamageableItem() ? s.getMaxDamage() : 0;
        return Money.saleCentsEach(p.getAsDouble(), enchantValue(s), max, s.getDamageValue());
    }
}
