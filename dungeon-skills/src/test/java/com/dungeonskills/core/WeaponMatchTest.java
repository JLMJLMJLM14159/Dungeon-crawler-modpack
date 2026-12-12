package com.dungeonskills.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WeaponMatchTest {
    @Test
    void greatswordMatches() {
        assertTrue(WeaponMatch.matches(List.of("greatsword", "zweiheander"), Set.of("handle_normal", "blade_greatsword"), Set.of()));
    }

    @Test void fullModuleNameMatches() { assertTrue(WeaponMatch.matches(List.of("blade_katana"), Set.of("blade_katana"), Set.of())); }

    @Test void swordIsNotGreatsword() { assertFalse(WeaponMatch.matches(List.of("greatsword"), Set.of("blade_sword"), Set.of())); }

    @Test void tagMatches() { assertTrue(WeaponMatch.matches(List.of("#minecraft:bows"), Set.of(), Set.of("minecraft:bows"))); }

    @Test void emptyHand() { assertFalse(WeaponMatch.matches(List.of("greatsword"), Set.of(), Set.of())); }
}
