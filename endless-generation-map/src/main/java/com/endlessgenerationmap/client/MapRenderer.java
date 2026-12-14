package com.endlessgenerationmap.client;

import com.endlessgenerationmap.MapSync;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;

/** Draws the dungeon map: one square per cell (chunk), rooms coloured by type, open doors as gaps between them. */
public final class MapRenderer {
    /** Colours by room type, in the order of RoomLibrary.TYPES: start, corridor, room, loot, rest, boss, exit. */
    public static final int[] TYPE_COLOURS = {0xFF4E9A4E, 0xFF8C8577, 0xFFB39762, 0xFFE2B63A, 0xFF4C8CD0, 0xFFC0392B, 0xFF9B4DCA};
    public static final int UNEXPLORED = 0xFF4A4A4A;
    private static final int BACKGROUND = 0xD0101010;
    private static final int DOOR = 0xFFE8E0CC;

    private MapRenderer() {}

    /**
     * @param centreX,centreZ map position (in cells, fractional) drawn at the middle of the box
     * @param cell            size of one cell in GUI pixels
     * @param mates           the other party members, drawn as coloured arrows with their names
     * @param pinMates        keep mates who are off the edge on the edge (the minimap), pointing the way they face
     */
    public static void draw(GuiGraphics g, MapSync.MapPacket map, int left, int top, int width, int height,
                            double centreX, double centreZ, float cell,
                            double playerX, double playerZ, float playerYaw,
                            java.util.List<MapSync.Mate> mates, boolean pinMates) {
        g.enableScissor(left, top, left + width, top + height);
        g.fill(left, top, left + width, top + height, BACKGROUND);
        double ox = left + width / 2.0 - centreX * cell;
        double oz = top + height / 2.0 - centreZ * cell;
        float inset = Math.max(1, cell * 0.12f);

        for (MapSync.MapRoom r : map.rooms()) {
            int x0 = (int) Math.round(ox + r.minCellX() * cell + inset);
            int z0 = (int) Math.round(oz + r.minCellZ() * cell + inset);
            int x1 = (int) Math.round(ox + (r.minCellX() + r.cellsX()) * cell - inset);
            int z1 = (int) Math.round(oz + (r.minCellZ() + r.cellsZ()) * cell - inset);
            if (x1 < left || z1 < top || x0 > left + width || z0 > top + height) continue;
            int colour = r.visited() ? TYPE_COLOURS[Math.min(r.type(), TYPE_COLOURS.length - 1)] : UNEXPLORED;
            g.fill(x0, z0, x1, z1, colour);
            // Faint lines between the cells of rooms bigger than one chunk.
            if (cell >= 10) {
                for (int i = 1; i < r.cellsX(); i++) {
                    int x = (int) Math.round(ox + (r.minCellX() + i) * cell);
                    g.fill(x, z0, x + 1, z1, 0x30000000);
                }
                for (int i = 1; i < r.cellsZ(); i++) {
                    int z = (int) Math.round(oz + (r.minCellZ() + i) * cell);
                    g.fill(x0, z, x1, z + 1, 0x30000000);
                }
            }
        }

        // Doors: a small bridge across the gap between the two rooms.
        float half = Math.max(1, cell * 0.14f);
        for (MapSync.MapDoor d : map.doors()) {
            double cx = ox + (d.cellX() + 0.5) * cell, cz = oz + (d.cellZ() + 0.5) * cell;
            Direction f = d.facing();
            double ex = cx + f.getStepX() * cell / 2, ez = cz + f.getStepZ() * cell / 2;
            int x0, z0, x1, z1;
            if (f.getAxis() == Direction.Axis.X) {
                x0 = (int) Math.round(ex - inset - 1); x1 = (int) Math.round(ex + inset + 1);
                z0 = (int) Math.round(ez - half); z1 = (int) Math.round(ez + half);
            } else {
                x0 = (int) Math.round(ex - half); x1 = (int) Math.round(ex + half);
                z0 = (int) Math.round(ez - inset - 1); z1 = (int) Math.round(ez + inset + 1);
            }
            g.fill(x0, z0, Math.max(x1, x0 + 1), Math.max(z1, z0 + 1), DOOR);
        }

        // Party members: an arrow in their colour, their name above it. Labels are smaller on the minimap.
        net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
        float textScale = pinMates ? 0.75f : 1f;
        for (MapSync.Mate m : mates) {
            double mx = ox + m.x() / 16 * cell, mz = oz + m.z() / 16 * cell;
            if (pinMates) {
                double[] at = com.endlessgenerationmap.EdgeClamp.clamp(mx, mz, left, top, left + width, top + height, 5);
                mx = at[0];
                mz = at[1];
            }
            int colour = MapSync.Mate.colour(m.slot());
            g.pose().pushPose();
            g.pose().translate(mx, mz, 0);
            g.pose().pushPose();
            g.pose().mulPose(Axis.ZP.rotationDegrees(m.yaw() - 180));
            arrow(g, 0xFF000000, 1);
            arrow(g, colour, 0);
            g.pose().popPose();
            g.pose().scale(textScale, textScale, 1);
            g.drawString(font, m.name(), -font.width(m.name()) / 2, -font.lineHeight - 6, colour, true);
            g.pose().popPose();
        }

        // The player: an arrow pointing the way they face, on top.
        double px = ox + playerX / 16 * cell, pz = oz + playerZ / 16 * cell;
        g.pose().pushPose();
        g.pose().translate(px, pz, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(playerYaw - 180));
        arrow(g, 0xFF000000, 1);
        arrow(g, 0xFFFFFFFF, 0);
        g.pose().popPose();
        g.disableScissor();
    }

    /** A small triangle pointing up, grown by {@code grow} pixels for an outline. */
    private static void arrow(GuiGraphics g, int colour, int grow) {
        for (int row = -grow; row < 7 + grow; row++) {
            int hw = Math.max(0, row) / 2 + grow;
            g.fill(-hw - 1, row - 4, hw + 1, row - 3, colour);
        }
    }
}
