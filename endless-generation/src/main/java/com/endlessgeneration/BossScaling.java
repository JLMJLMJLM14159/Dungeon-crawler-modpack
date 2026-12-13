package com.endlessgeneration;

/** Multipliers for a floor's boss: weak on floor 1, a fixed step stronger every floor after. */
public final class BossScaling {
    private BossScaling() {}

    public static double health(int floor, double floor1, double perFloor) {
        return scale(floor, floor1, perFloor);
    }

    public static double damage(int floor, double floor1, double perFloor) {
        return scale(floor, floor1, perFloor);
    }

    private static double scale(int floor, double floor1, double perFloor) {
        return floor1 + perFloor * (Math.max(floor, 1) - 1);
    }
}
