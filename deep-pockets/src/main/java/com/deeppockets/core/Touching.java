package com.deeppockets.core;

import java.util.List;
import java.util.function.Predicate;

/** Whether any of some blocks has a given block (a lockbox) right next to it, on one of its six sides. */
public final class Touching {
    private Touching() {}

    public record Pos(int x, int y, int z) {}

    public static boolean any(List<Pos> blocks, Predicate<Pos> isLockbox) {
        for (Pos b : blocks)
            for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}})
                if (isLockbox.test(new Pos(b.x() + d[0], b.y() + d[1], b.z() + d[2]))) return true;
        return false;
    }
}
