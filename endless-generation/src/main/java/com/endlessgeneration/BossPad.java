package com.endlessgeneration;

/**
 * The 2x2 pad in front of the boss room's walled-up way in. Doorways are the middle 4 blocks of a 16-block wall
 * (6..9 of the cell) and a door's marker sits on 7, or on 8 when the room is turned, so the pad covers 7 and 8 along
 * the wall and the first two floor rows in front of the doorway: centred on the doorway.
 */
public final class BossPad {
    private BossPad() {}

    /**
     * The pad's corner with the smallest x and z, for a door marker at (doorX, doorZ) facing (faceX, faceZ) (out of the
     * room the pad is in, towards the boss room).
     */
    public static int[] corner(int doorX, int doorZ, int faceX, int faceZ) {
        int x1 = doorX - faceX, x2 = doorX - 2 * faceX, z1 = doorZ - faceZ, z2 = doorZ - 2 * faceZ;
        if (faceX != 0) z2 = doorZ + partner(doorZ);   // the wall runs along z
        else x2 = doorX + partner(doorX);              // the wall runs along x
        return new int[] {Math.min(x1, x2), Math.min(z1, z2)};
    }

    /** +1 if the marker is on block 7 of its cell (the other middle block is 8), -1 if it's on 8. */
    static int partner(int alongWall) {
        return Math.floorMod(alongWall, RoomLibrary.CELL) == 8 ? -1 : 1;
    }

    public static boolean on(int x, int z, int[] corner) {
        return x >= corner[0] && x <= corner[0] + 1 && z >= corner[1] && z <= corner[1] + 1;
    }
}
