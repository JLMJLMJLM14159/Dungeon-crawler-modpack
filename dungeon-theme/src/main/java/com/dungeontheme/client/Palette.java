package com.dungeontheme.client;

/**
 * The colour rules: vanilla's grey GUI palette becomes the dark dungeon colours; anything coloured stays as it is.
 * Pure functions on ARGB ints, so they can be tested without Minecraft.
 */
public final class Palette {
    public static final int BG = 0xFF141317;
    public static final int PANEL = 0xFF23212A;
    public static final int BORDER = 0xFF3A3642;
    public static final int ACCENT = 0xFFE0A040;
    public static final int TEXT = 0xFFE8E4DC;

    /** Grey level → colour. Every channel only goes up, so light/dark bevels keep their shape. */
    private static final int[] LEVELS = {0x00, 0x37, 0x55, 0x8B, 0xC6, 0xFF};
    private static final int[] RAMP = {0x0A090C, 0x141317, 0x18171C, 0x1B1A20, 0x23212A, 0x3A3642};
    /** The same for the hovered button: amber, to match the accent colour. */
    private static final int[] HOVER_RAMP = {0x140C04, 0x2A1C0C, 0x3A2810, 0x4A3416, 0x5A4220, 0x8A6428};

    private Palette() {
    }

    /** A pixel of a menu texture. */
    public static int pixel(int argb) {
        if (!isGrey(argb) && !isParchment(argb)) {
            return argb;
        }
        return ramp(argb, RAMP);
    }

    /** A pixel of the hovered button, whatever its colour (vanilla's is a light blue-grey). */
    public static int hoverPixel(int argb) {
        return ramp(argb, HOVER_RAMP);
    }

    /** Menu text: vanilla's dark label greys (and plain black) become light; every other colour stays. */
    public static int text(int color, boolean shadow) {
        if (shadow) {
            return color;
        }
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (max <= 0x40 && max - min <= 0x08) {
            return (color & 0xFF000000) | (TEXT & 0xFFFFFF);
        }
        if (max <= 0x70 && isParchment(color)) {
            // the enchanting table's option text: light tan, dimmer when the option can't be afforded
            return (color & 0xFF000000) | (max < 0x50 ? PARCHMENT_DIM_TEXT : PARCHMENT_TEXT);
        }
        return color;
    }

    private static final int PARCHMENT_TEXT = 0xD8C8A8;
    private static final int PARCHMENT_DIM_TEXT = 0x8A7E68;

    /** Vanilla's tan "paper" (enchanting options, anvil name field): warm, low saturation, red only just above green. */
    static boolean isParchment(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        if (r < 24 || r < g || g < b) {
            return false;
        }
        float saturation = (r - b) / (float) r;
        return saturation >= 0.18f && saturation <= 0.34f && r - g <= 0.12f * r;
    }

    static boolean isGrey(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return max < 24 || (max - min) < 0.18f * max;
    }

    private static int ramp(int argb, int[] ramp) {
        int alpha = argb & 0xFF000000;
        if (alpha == 0) {
            return argb;
        }
        int level = (((argb >> 16) & 0xFF) + ((argb >> 8) & 0xFF) + (argb & 0xFF)) / 3;
        int i = 1;
        while (i < LEVELS.length - 1 && level > LEVELS[i]) {
            i++;
        }
        float t = (level - LEVELS[i - 1]) / (float) (LEVELS[i] - LEVELS[i - 1]);
        t = Math.max(0, Math.min(1, t));
        int from = ramp[i - 1];
        int to = ramp[i];
        int r = lerp((from >> 16) & 0xFF, (to >> 16) & 0xFF, t);
        int g = lerp((from >> 8) & 0xFF, (to >> 8) & 0xFF, t);
        int b = lerp(from & 0xFF, to & 0xFF, t);
        return alpha | r << 16 | g << 8 | b;
    }

    private static int lerp(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }
}
