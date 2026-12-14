package com.baseshop.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {
    @Test
    void buyRoundsUpToACentAndIsAtLeastOne() {
        assertEquals(500, Money.buyCents(5.0));
        assertEquals(124, Money.buyCents(1.234));
        assertEquals(1, Money.buyCents(0.001));
    }

    @Test
    void saleIsHalfTimesDurabilityRoundedDown() {
        assertEquals(500, Money.saleCentsEach(10, 0, 0, 0));
        assertEquals(5, Money.saleCentsEach(10, 0, 100, 99));
        assertEquals(1500, Money.saleCentsEach(20, 40, 100, 50));
    }

    @Test
    void tinyValueIsWorthNothing() {
        assertEquals(0, Money.saleCentsEach(0.008, 0, 0, 0));
    }

    @Test
    void sellingNeverBeatsBuying() {
        Random rnd = new Random(7);
        for (int i = 0; i < 10_000; i++) {
            double p = 0.001 + rnd.nextDouble() * 10_000;
            assertTrue(Money.saleCentsEach(p, 0, 0, 0) < Money.buyCents(p), "price " + p);
        }
    }

    @Test
    void stackPaysSameAsSingles() {
        long singles = 0;
        for (int i = 0; i < 64; i++) singles += Money.saleCentsEach(0.37, 0, 0, 0);
        assertEquals(singles, Money.saleCentsEach(0.37, 0, 0, 0) * 64);
    }

    @Test
    void durabilityLeft() {
        assertEquals(1.0, Money.durabilityLeft(0, 0));
        assertEquals(0.25, Money.durabilityLeft(100, 75));
        assertEquals(0.0, Money.durabilityLeft(100, 150));
    }

    @Test
    void formatsDollars() {
        assertEquals("$12.50", Money.format(1250));
        assertEquals("$0.05", Money.format(5));
        assertEquals("$0.00", Money.format(0));
        assertEquals("-$3.20", Money.format(-320));
    }

    @Test
    void parsesDollars() {
        assertEquals(1250, Money.parseDollars("12.5"));
        assertEquals(-300, Money.parseDollars("-3"));
    }
}
