package com.manacharms;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ModularRulesTest {
    @Test
    void everyEffectHasItsSpecStone() {
        assertEquals("minecraft:feather", Effect.DASH.defaultStone());
        assertEquals("minecraft:nether_star", Effect.LAST_STAND.defaultStone());
        assertEquals("minecraft:netherite_scrap", Effect.BERSERKER.defaultStone());
        assertEquals(19, Effect.values().length);
        assertEquals(11, Arrays.stream(Effect.values()).filter(Effect::ring).count());
        assertEquals(19, Arrays.stream(Effect.values()).map(Effect::defaultStone).distinct().count());
    }

    @Test
    void legacyItemsMapToEffects() {
        assertEquals(Effect.DASH, Effect.byLegacyItem("manacharms:dash_ring"));
        assertEquals(Effect.MANA_CRYSTAL, Effect.byLegacyItem("manacharms:mana_crystal"));
        assertNull(Effect.byLegacyItem("manacharms:leap_ring"));
        assertEquals(Effect.LAST_STAND, Effect.byId("last_stand"));
    }

    @Test
    void stonesParseAndSkipBadEntries() {
        Map<String, Effect> s = ModularRules.parseStones(List.of("dash=minecraft:feather", "nonsense", "bolt = minecraft:blaze_rod", "nope=minecraft:dirt"));
        assertEquals(Map.of("minecraft:feather", Effect.DASH, "minecraft:blaze_rod", Effect.BOLT), s);
    }

    @Test
    void effectNeedsAKnownStoneOfTheRightKind() {
        Map<String, Effect> s = Map.of("minecraft:feather", Effect.DASH, "minecraft:bone", Effect.STRENGTH);
        assertEquals(Effect.DASH, ModularRules.effectFor(s, "minecraft:feather", true));
        assertNull(ModularRules.effectFor(s, "minecraft:bone", true));
        assertEquals(Effect.STRENGTH, ModularRules.effectFor(s, "minecraft:bone", false));
        assertNull(ModularRules.effectFor(s, null, true));
        assertNull(ModularRules.effectFor(s, "minecraft:dirt", true));
    }

    @Test
    void bandBonusDefaultsAndUnknown() {
        Map<String, Double> b = ModularRules.parseBands(List.of("copper=0", "iron=0.10", "gold=0.20", "diamond=0.35", "netherite=0.50", "bad"));
        assertEquals(0.35, ModularRules.bandBonus(b, "diamond"), 1e-9);
        assertEquals(0.0, ModularRules.bandBonus(b, "wood"), 1e-9);
        assertEquals(0.0, ModularRules.bandBonus(b, null), 1e-9);
    }

    @Test
    void oneOfEachEffect() {
        assertFalse(ModularRules.canWear(List.of(Effect.DASH), Effect.DASH));
        assertTrue(ModularRules.canWear(List.of(Effect.DASH), Effect.BOLT));
        assertTrue(ModularRules.canWear(List.of(Effect.DASH), null));
    }

    @Test
    void oldItemOnlyConvertsToTheSameEffect() {
        assertTrue(ModularRules.keepsEffect(Effect.DASH, Effect.DASH));
        assertFalse(ModularRules.keepsEffect(Effect.DASH, null));
        assertFalse(ModularRules.keepsEffect(Effect.DASH, Effect.BOLT));
    }
}
