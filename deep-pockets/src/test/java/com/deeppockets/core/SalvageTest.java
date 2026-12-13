package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SalvageTest {
    @Test
    void halvesHowManyRoundingUp() {
        assertEquals(2, Salvage.count(3));
        assertEquals(1, Salvage.count(1));
        assertEquals(2, Salvage.count(4));
        assertEquals(256, Salvage.count(512));
        assertEquals(0, Salvage.count(0));
    }

    @Test
    void toolsKeepHalfTheirDurabilityRoundingUp() {
        assertEquals(98, Salvage.damage(100, 97));   // 3 left -> 2 left
        assertEquals(99, Salvage.damage(100, 99));   // 1 left stays 1
        assertEquals(50, Salvage.damage(100, 0));    // brand new -> half
        assertEquals(780, Salvage.damage(1561, 0));  // 1561 left -> 781 left
    }
}
