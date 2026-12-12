package com.dungeonskills.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {
    @Test
    void inventoryFirstThenStorage() {
        assertArrayEquals(new long[]{10, 6}, Payment.split(10, 100, 16));
        assertArrayEquals(new long[]{16, 0}, Payment.split(40, 100, 16));
        assertArrayEquals(new long[]{0, 16}, Payment.split(0, 16, 16));
    }

    @Test
    void notEnoughBetweenThemIsNull() {
        assertNull(Payment.split(5, 10, 16));
    }

    @Test
    void freeRespecTakesNothing() {
        assertArrayEquals(new long[]{0, 0}, Payment.split(0, 0, 0));
    }
}
