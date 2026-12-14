package com.endlessgenerationmap;

/** Keeps a point inside a box, pulled in towards the box's middle along the line to it, so it keeps its direction. */
public final class EdgeClamp {
    private EdgeClamp() {}

    /**
     * @return {x, z, 1 if it was moved else 0}: (x, z) itself when it's at least {@code margin} inside the box
     *         left..right, top..bottom, else the point on that inner edge on the line from the middle to (x, z).
     */
    public static double[] clamp(double x, double z, double left, double top, double right, double bottom, double margin) {
        double cx = (left + right) / 2, cz = (top + bottom) / 2;
        double hw = (right - left) / 2 - margin, hh = (bottom - top) / 2 - margin;
        double dx = x - cx, dz = z - cz;
        double scale = 1;
        if (Math.abs(dx) > hw) scale = Math.min(scale, hw / Math.abs(dx));
        if (Math.abs(dz) > hh) scale = Math.min(scale, hh / Math.abs(dz));
        if (scale >= 1) return new double[] {x, z, 0};
        return new double[] {cx + dx * scale, cz + dz * scale, 1};
    }
}
