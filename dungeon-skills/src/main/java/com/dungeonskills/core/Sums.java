package com.dungeonskills.core;

import java.util.Collection;

/** Adds up a reward over every skill that gives it: each entry is {skills unlocked, value per skill}. */
public final class Sums {
    private Sums() {}

    /** Values are percents; the result is a fraction (2 × 10% + 1 × 10% = 0.3). */
    public static double bonus(Collection<int[]> countAndPercent) {
        double total = 0;
        for (int[] e : countAndPercent) total += e[0] * e[1] / 100.0;
        return total;
    }

    public static int points(Collection<int[]> countAndPoints) {
        int total = 0;
        for (int[] e : countAndPoints) total += e[0] * e[1];
        return total;
    }
}
