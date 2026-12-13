package com.deeppockets.core;

/**
 * Died or gave up: what was in Temporary is halved (rounded up) and kept. Tools and armour are kept whole but lose half
 * of the durability they had left (rounded up).
 */
public final class Salvage {
    private Salvage() {}

    /** How many of {@code n} are kept: half, rounded up (3 -> 2, 1 -> 1). */
    public static long count(long n) {
        return n <= 0 ? 0 : (n + 1) / 2;
    }

    /** The damage a tool ends up with: half of what it had left is kept, rounded up (3 left -> 2 left). */
    public static int damage(int maxDamage, int damage) {
        int left = Math.max(0, maxDamage - damage);
        return maxDamage - (int) count(left);
    }
}
