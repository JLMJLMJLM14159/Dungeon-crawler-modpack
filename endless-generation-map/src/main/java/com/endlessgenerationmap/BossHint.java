package com.endlessgenerationmap;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Where the floor's boss room is, for a player wearing the seeker's circlet. Once Endless Generation has placed it
 * ({@code exact}), the room itself; before that only its direction and distance are decided, so a one-cell guess at
 * the floor's edge straight towards it (the room goes somewhere along that edge).
 */
public record BossHint(boolean exact, int minCellX, int minCellZ, int cellsX, int cellsZ) {
    public static BossHint room(int minCellX, int minCellZ, int cellsX, int cellsZ) {
        return new BossHint(true, minCellX, minCellZ, cellsX, cellsZ);
    }

    /** {@code stepX, stepZ}: the boss direction; {@code floorSize}: how many cells from the start room it is. */
    public static BossHint estimate(int startCellX, int startCellZ, int stepX, int stepZ, int floorSize) {
        return new BossHint(false, startCellX + stepX * floorSize, startCellZ + stepZ * floorSize, 1, 1);
    }

    public double centreX() { return minCellX + cellsX / 2.0; }

    public double centreZ() { return minCellZ + cellsZ / 2.0; }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(exact);
        buf.writeVarInt(minCellX);
        buf.writeVarInt(minCellZ);
        buf.writeVarInt(cellsX);
        buf.writeVarInt(cellsZ);
    }

    public static BossHint decode(FriendlyByteBuf buf) {
        return new BossHint(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }
}
