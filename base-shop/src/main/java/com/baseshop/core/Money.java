package com.baseshop.core;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money rules. Balances are whole cents; prices are dollars as doubles until they're paid. */
public final class Money {
    private static final double NUDGE = 1e-9;   // so 5.0000000001 / 4.9999999999 from float maths land on the right cent

    private Money() {}

    /** What buying one costs: rounded up to the cent, never free. */
    public static long buyCents(double price) {
        return Math.max(1, (long) Math.ceil(price * 100 - NUDGE));
    }

    /** How much of the item's durability is left, 0..1 (1 for items that don't wear out). */
    public static double durabilityLeft(int maxDamage, int damage) {
        if (maxDamage <= 0) return 1;
        return Math.max(0, Math.min(1, (maxDamage - damage) / (double) maxDamage));
    }

    /** What selling one pays: half of (price + enchantments), times durability left, rounded down to the cent. */
    public static long saleCentsEach(double price, double enchantValue, int maxDamage, int damage) {
        double v = (price + enchantValue) / 2 * durabilityLeft(maxDamage, damage) * 100;
        return Math.max(0, (long) Math.floor(v + NUDGE));
    }

    public static String format(long cents) {
        String sign = cents < 0 ? "-" : "";
        long a = Math.abs(cents);
        return String.format("%s$%d.%02d", sign, a / 100, a % 100);
    }

    /** "12.5" → 1250. Throws NumberFormatException for anything that isn't a number. */
    public static long parseDollars(String s) {
        return new BigDecimal(s.trim()).movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
