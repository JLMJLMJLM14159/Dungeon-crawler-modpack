package com.dungeonskills.core;

/** Paying a cost from two places: the inventory first, then storage. */
public final class Payment {
    private Payment() {}

    /** @return {from inventory, from storage}, or null if the two together don't have enough */
    public static long[] split(long inInventory, long inStorage, long cost) {
        if (inInventory + inStorage < cost) return null;
        long fromInv = Math.min(inInventory, cost);
        return new long[]{fromInv, cost - fromInv};
    }
}
