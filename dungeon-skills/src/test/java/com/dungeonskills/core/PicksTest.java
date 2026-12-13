package com.dungeonskills.core;

import com.dungeonskills.core.Picks.Choice;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.dungeonskills.core.Picks.ClassPick.*;
import static com.dungeonskills.core.Picks.SubPick.*;
import static org.junit.jupiter.api.Assertions.*;

class PicksTest {
    @Test
    void nothingPicked() {
        Choice c = Picks.from(Set.of());
        assertEquals(new Choice(null, null), c);
        assertFalse(c.complete());
        assertEquals(Set.of(), Picks.visibleTrees(c));
    }

    @Test
    void tankBulwark() {
        Choice c = Picks.from(Set.of("tank", "tank_bulwark", "perk_health_1"));
        assertEquals(new Choice(TANK, BULWARK), c);
        assertTrue(c.complete());
        assertEquals(Set.of("tank", "bulwark"), Picks.visibleTrees(c));
    }

    @Test
    void rogueArcherSharesArcherTree() {
        assertEquals(Set.of("rogue", "archer"), Picks.visibleTrees(Picks.from(Set.of("rogue", "rogue_archer"))));
        assertEquals(Set.of("tank", "archer"), Picks.visibleTrees(Picks.from(Set.of("tank", "tank_archer"))));
        assertEquals(new Choice(ROGUE, WIZARD), Picks.from(Set.of("rogue", "rogue_wizard")));
    }

    @Test
    void classOnlyIsIncomplete() {
        Choice c = Picks.from(Set.of("rogue"));
        assertFalse(c.complete());
        assertEquals(Set.of("rogue"), Picks.visibleTrees(c));
    }

    @Test
    void missingNamesOnlyThoseWithoutPicks() {
        Map<String, Choice> m = new LinkedHashMap<>();
        m.put("Leader", new Choice(TANK, BULWARK));
        m.put("Alex", new Choice(TANK, null));
        m.put("Sam", new Choice(null, null));
        assertEquals(List.of("Alex", "Sam"), Picks.missing(m));
    }

    @Test
    void runTreesOnlyShowDuringARun() {
        Picks.Choice c = Picks.from(Set.of("tank", "tank_bulwark"));
        assertEquals(Set.of("tank", "bulwark"), Picks.visibleTrees(c, true));
        assertEquals(Set.of(), Picks.visibleTrees(c, false));
    }
}
