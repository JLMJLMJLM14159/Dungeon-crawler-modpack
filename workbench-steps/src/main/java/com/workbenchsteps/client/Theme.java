package com.workbenchsteps.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The dark dungeon colours, and the few shapes everything is drawn from. */
public final class Theme {
    public static final int BG = 0xFF141317;
    public static final int PANEL = 0xFF23212A;
    public static final int BORDER = 0xFF3A3642;
    public static final int ROW = 0xFF2C2933;
    public static final int ROW_HOVER = 0xFF37333F;
    public static final int ROW_SELECTED = 0xFF3D3320;
    public static final int ACCENT = 0xFFE0A040;
    public static final int TEXT = 0xFFE8E4DC;
    public static final int MUTED = 0xFFA8A1AE;
    public static final int GOOD = 0xFF8FD18F;
    public static final int BAD = 0xFFF08A7A;
    public static final int DONE = 0xFF2A3A2A;
    public static final int SLOT = 0xFF141317;

    private Theme() {
    }

    /** A filled box with a 1px border. */
    public static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        box(g, x, y, w, h, PANEL, BORDER);
    }

    /** A flat button: amber when it's the main action, grey otherwise, dim when disabled. */
    public static void button(GuiGraphics g, int x, int y, int w, int h, Component label, boolean primary, boolean enabled,
                              boolean hovered) {
        int fill = !enabled ? ROW : primary ? (hovered ? 0xFFF0B860 : ACCENT) : (hovered ? ROW_HOVER : ROW);
        int border = primary && enabled ? ACCENT : BORDER;
        box(g, x, y, w, h, fill, border);
        int color = !enabled ? 0xFF6E6875 : primary ? 0xFF141317 : TEXT;
        var font = Minecraft.getInstance().font;
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, color, false);
    }

    /** A slot background (18×18, item drawn at +1,+1). */
    public static void slot(GuiGraphics g, int x, int y) {
        box(g, x, y, 18, 18, SLOT, BORDER);
    }
}
