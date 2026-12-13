package com.deeppockets.core;

/** Which side of a container screen the Deep Pockets list goes on. */
public final class PanelSide {
    private PanelSide() {}

    /**
     * The right, out of the way of Curios' slots on the left; the left only when the right is too small for the list
     * and the left has more room.
     */
    public static boolean onLeft(int leftSpace, int rightSpace, int minSpace) {
        return rightSpace < minSpace && leftSpace > rightSpace;
    }
}
