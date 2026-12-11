package com.workbenchsteps.flow;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** One stat before and after a change, for the "Now → After" list. */
public record StatDiff(String name, double before, double after, boolean lowerIsBetter) {
    private static final double EPSILON = 1e-4;

    public boolean changed() {
        return Math.abs(after - before) > EPSILON;
    }

    /** +1 if the change is an improvement, -1 if it's worse, 0 if unchanged. */
    public int direction() {
        if (!changed()) {
            return 0;
        }
        int up = after > before ? 1 : -1;
        return lowerIsBetter ? -up : up;
    }

    /** Up to two decimals, without trailing zeros: 4.8, 265, 7.68. */
    public static String format(double v) {
        BigDecimal d = BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        return d.scale() < 0 ? d.setScale(0).toPlainString() : d.toPlainString();
    }
}
