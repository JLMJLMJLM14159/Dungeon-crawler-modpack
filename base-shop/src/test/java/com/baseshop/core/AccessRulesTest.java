package com.baseshop.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccessRulesTest {
    @Test
    void closedInTheDungeon() { assertFalse(AccessRules.canOpen(true, false)); }

    @Test
    void closedDuringARun() { assertFalse(AccessRules.canOpen(false, true)); }

    @Test
    void openAtTheBase() { assertTrue(AccessRules.canOpen(false, false)); }
}
