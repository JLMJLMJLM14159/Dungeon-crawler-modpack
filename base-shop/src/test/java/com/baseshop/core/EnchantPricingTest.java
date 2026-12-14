package com.baseshop.core;

import com.baseshop.core.EnchantPricing.Ench;
import com.baseshop.core.EnchantPricing.Rarity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EnchantPricingTest {
    private static Ench sharp(int lvl) { return new Ench("minecraft:sharpness", lvl, Rarity.COMMON, false, false); }

    @Test
    void commonIsFivePerLevel() {
        assertEquals(25.0, EnchantPricing.value(List.of(sharp(5)), Map.of()));
    }

    @Test
    void treasureIsDouble() {
        assertEquals(40.0, EnchantPricing.value(List.of(new Ench("minecraft:mending", 1, Rarity.RARE, true, false)), Map.of()));
    }

    @Test
    void curseIsWorthNothing() {
        assertEquals(0.0, EnchantPricing.value(List.of(new Ench("minecraft:vanishing_curse", 1, Rarity.VERY_RARE, true, true)), Map.of()));
    }

    @Test
    void overrideReplacesPerLevelPrice() {
        assertEquals(40.0, EnchantPricing.value(List.of(sharp(5)), Map.of("minecraft:sharpness", 8.0)));
    }

    @Test
    void levelsAboveVanillaFollowTheLine() {
        assertEquals(50.0, EnchantPricing.value(List.of(sharp(10)), Map.of()));
    }

    @Test
    void enchantmentsAddUp() {
        assertEquals(25.0 + 30.0, EnchantPricing.value(List.of(sharp(5),
                new Ench("minecraft:unbreaking", 3, Rarity.UNCOMMON, false, false)), Map.of()));
    }

    @Test
    void anvilNeverProfits() {
        for (Rarity r : Rarity.values())
            for (boolean t : new boolean[]{false, true})
                for (int n = 1; n <= 20; n++) {
                    double a = EnchantPricing.value(List.of(new Ench("x", n, r, t, false)), Map.of());
                    double b = EnchantPricing.value(List.of(new Ench("x", n + 1, r, t, false)), Map.of());
                    assertTrue(b <= 2 * a, r + " " + t + " " + n);
                }
    }
}
