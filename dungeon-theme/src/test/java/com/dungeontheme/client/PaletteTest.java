package com.dungeontheme.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PaletteTest {
    private static int lum(int argb) {
        return ((argb >> 16) & 0xFF) * 299 + ((argb >> 8) & 0xFF) * 587 + (argb & 0xFF) * 114;
    }

    private static int grey(int g) {
        return 0xFF000000 | g << 16 | g << 8 | g;
    }

    @Test
    void panelGreyBecomesPanel() {
        assertEquals(0xFF23212A, Palette.pixel(0xFFC6C6C6));
    }

    @Test
    void whiteBevelBecomesBorder() {
        assertEquals(0xFF3A3642, Palette.pixel(0xFFFFFFFF));
    }

    @Test
    void rampKeepsOrder() {
        for (int g = 1; g < 256; g++) {
            assertTrue(lum(Palette.pixel(grey(g - 1))) <= lum(Palette.pixel(grey(g))), "grey " + g);
        }
    }

    @Test
    void slotDarkerThanPanel() {
        assertTrue(lum(Palette.pixel(0xFF8B8B8B)) < lum(Palette.pixel(0xFFC6C6C6)));
    }

    @Test
    void colouredPixelKept() {
        assertEquals(0xFFFF8000, Palette.pixel(0xFFFF8000));
        assertEquals(0xFF3FA9F5, Palette.pixel(0xFF3FA9F5));
    }

    @Test
    void alphaKept() {
        assertEquals(0x80, Palette.pixel(0x80C6C6C6) >>> 24);
        assertEquals(0x00000000, Palette.pixel(0x00000000));
    }

    @Test
    void hoverIsAmber() {
        int c = Palette.hoverPixel(0xFFA0A0A0);
        assertTrue(((c >> 16) & 0xFF) - (c & 0xFF) >= 0x30, Integer.toHexString(c));
    }

    @Test
    void labelGreyBecomesText() {
        assertEquals(0xE8E4DC, Palette.text(0x404040, false));
        assertEquals(0xE8E4DC, Palette.text(0x3F3F3F, false));
        assertEquals(0xE8E4DC, Palette.text(0x000000, false));
    }

    @Test
    void otherTextKept() {
        assertEquals(0xFFFFFF, Palette.text(0xFFFFFF, true));
        assertEquals(0xFF5555, Palette.text(0xFF5555, false));
        assertEquals(0x404040, Palette.text(0x404040, true));
    }

    @Test
    void parchmentTanBecomesDark() {
        // vanilla's enchanting option panels and anvil name field
        for (int c : new int[] {0xFFA09172, 0xFFE0CA9F, 0xFF51493A}) {
            int out = Palette.pixel(c);
            int max = Math.max((out >> 16) & 0xFF, Math.max((out >> 8) & 0xFF, out & 0xFF));
            assertTrue(max <= 0x3A, Integer.toHexString(c) + " -> " + Integer.toHexString(out));
        }
    }

    @Test
    void woodAndGoldKept() {
        assertEquals(0xFFA2824E, Palette.pixel(0xFFA2824E)); // oak planks
        assertEquals(0xFFFCDB4C, Palette.pixel(0xFFFCDB4C)); // gold
    }

    @Test
    void enchantingTextLightened() {
        int out = Palette.text(0x685E4A, false);
        assertTrue(((out >> 8) & 0xFF) >= 0x90, Integer.toHexString(out));
    }
}
