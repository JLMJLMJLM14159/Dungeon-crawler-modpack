package com.sturdyanvils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SealRulesTest {
    @Test void sealsDamageable() { assertTrue(SealRules.canSeal(true, false)); }

    @Test void refusesUndamageable() { assertFalse(SealRules.canSeal(false, false)); }

    @Test void refusesAlreadyUnbreakable() { assertFalse(SealRules.canSeal(true, true)); }
}
