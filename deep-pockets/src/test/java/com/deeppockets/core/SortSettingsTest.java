package com.deeppockets.core;

import com.deeppockets.core.SortOrder.Group;
import com.deeppockets.core.SortOrder.Mode;
import com.deeppockets.core.SortOrder.Settings;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SortSettingsTest {
    private static int cmp(Settings s, Group ga, String na, long ca, Group gb, String nb, long cb) {
        return s.compare(ga, na, 0, ca, gb, nb, 0, cb);
    }

    @Test void defaultIsByKind() {
        Settings s = Settings.parse("KIND", List.of());
        assertEquals(Mode.KIND, s.mode());
        assertTrue(cmp(s, Group.WEAPON, "Zzz", 1, Group.BLOCK, "Aaa", 1) < 0);
    }

    @Test void nameModeIgnoresKind() {
        Settings s = Settings.parse("NAME", List.of());
        assertTrue(cmp(s, Group.BLOCK, "Apple", 1, Group.WEAPON, "Sword", 1) < 0);
    }

    @Test void countModePutsBiggestFirstThenName() {
        Settings s = Settings.parse("COUNT", List.of());
        assertTrue(cmp(s, Group.WEAPON, "Sword", 1, Group.BLOCK, "Stone", 300) > 0);
        assertTrue(cmp(s, Group.BLOCK, "Dirt", 64, Group.BLOCK, "Stone", 64) < 0);
    }

    @Test void offDoesNotSort() {
        assertFalse(Settings.parse("OFF", List.of()).sorts());
        assertTrue(Settings.parse("KIND", List.of()).sorts());
    }

    @Test void groupOrderCanBeChangedAndMissingGroupsGoLast() {
        Settings s = Settings.parse("KIND", List.of("food", "BLOCK"));
        assertEquals(List.of(Group.FOOD, Group.BLOCK, Group.WEAPON, Group.ARMOUR, Group.TOOL, Group.AMMO,
                Group.POTION, Group.CHARM, Group.MATERIAL, Group.OTHER), s.groups());
        assertTrue(cmp(s, Group.FOOD, "Zzz", 1, Group.WEAPON, "Aaa", 1) < 0);
        assertTrue(cmp(s, Group.BLOCK, "Zzz", 1, Group.WEAPON, "Aaa", 1) < 0);
    }

    @Test void badValuesFallBackToDefaults() {
        Settings s = Settings.parse("sideways", List.of("NOPE", "FOOD", "FOOD"));
        assertEquals(Mode.KIND, s.mode());
        assertEquals(Group.FOOD, s.groups().get(0));
        assertEquals(Group.values().length, s.groups().size());
    }
}
