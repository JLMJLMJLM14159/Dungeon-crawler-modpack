package com.dungeonskills.core;

/** A permanent point for each boss beaten on a floor deeper than any cleared before. */
public final class FloorPoints {
    private FloorPoints() {}

    public static boolean earns(int deepestCleared, int clearedFloor) {
        return clearedFloor > deepestCleared;
    }
}
