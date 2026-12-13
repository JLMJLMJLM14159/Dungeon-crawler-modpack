package com.dungeonorbs;

import com.dungeonorbs.OrbRules.Kind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrbRulesTest {
    private static Kind pick(double roll, boolean mana) { return OrbRules.pick(roll, 0.08, 0.06, 0.03, mana); }

    @Test void healthFirst() { assertEquals(Kind.HEALTH, pick(0.05, true)); }

    @Test void manaNext() { assertEquals(Kind.MANA, pick(0.10, true)); }

    @Test void manaSkippedWithoutManaBar() { assertNull(pick(0.10, false)); }

    @Test void buffAfter() { assertEquals(Kind.BUFF, pick(0.15, true)); }

    @Test void nothingMostly() { assertNull(pick(0.5, true)); }
}
