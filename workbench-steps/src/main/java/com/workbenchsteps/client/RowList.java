package com.workbenchsteps.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A scrolling list of one-line rows, used for the parts tree, the options and the skins. Rows can be indented, carry a
 * right-hand note, and be greyed out (still hoverable, so the reason can be shown, but not pickable).
 */
public final class RowList<T> {
    public static final int ROW_H = 12;

    /** One row. {@code note} is drawn on the right in {@code noteColor}. */
    public record Row<T>(T value, Component label, int indent, Component note, int noteColor, boolean enabled) {
        public static <T> Row<T> of(T value, Component label) {
            return new Row<>(value, label, 0, Component.empty(), Theme.MUTED, true);
        }
    }

    private List<Row<T>> rows = new ArrayList<>();
    private int x, y, w, h;
    private double scroll;
    private T selected;
    private Component emptyText = Component.empty();
    private Consumer<T> onPick = v -> { };

    public void setBounds(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        clampScroll();
    }

    public void setRows(List<Row<T>> rows) {
        this.rows = rows;
        clampScroll();
    }

    public List<Row<T>> rows() {
        return rows;
    }

    public void setEmptyText(Component text) {
        this.emptyText = text;
    }

    public void onPick(Consumer<T> onPick) {
        this.onPick = onPick;
    }

    public void select(T value) {
        this.selected = value;
    }

    public T selected() {
        return selected;
    }

    public void resetScroll() {
        scroll = 0;
    }

    private int maxScroll() {
        return Math.max(0, rows.size() * ROW_H - h);
    }

    private void clampScroll() {
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    public boolean isOver(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** The row under the mouse, or null. */
    public Row<T> rowAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        int i = (int) ((my - y + scroll) / ROW_H);
        return i >= 0 && i < rows.size() ? rows.get(i) : null;
    }

    public void render(GuiGraphics g, int mx, int my) {
        Theme.box(g, x - 1, y - 1, w + 2, h + 2, Theme.BG, Theme.BORDER);
        Font font = Minecraft.getInstance().font;
        if (rows.isEmpty()) {
            g.drawString(font, emptyText, x + 4, y + 4, Theme.MUTED, false);
            return;
        }
        Row<T> hover = rowAt(mx, my);
        g.enableScissor(x, y, x + w, y + h);
        int bar = maxScroll() > 0 ? 3 : 0;
        for (int i = 0; i < rows.size(); i++) {
            int ry = y + i * ROW_H - (int) scroll;
            if (ry + ROW_H <= y || ry >= y + h) {
                continue;
            }
            Row<T> row = rows.get(i);
            boolean sel = selected != null && selected.equals(row.value());
            int fill = sel ? Theme.ROW_SELECTED : row == hover ? Theme.ROW_HOVER : (i % 2 == 0 ? Theme.ROW : Theme.PANEL);
            g.fill(x, ry, x + w - bar, ry + ROW_H, fill);
            if (sel) {
                g.fill(x, ry, x + 2, ry + ROW_H, Theme.ACCENT);
            }
            String noteText = font.plainSubstrByWidth(row.note().getString(), w / 3);
            int noteW = font.width(noteText);
            int lx = x + 4 + row.indent() * 8;
            int maxLabel = x + w - bar - 4 - (noteW > 0 ? noteW + 6 : 0) - lx;
            String label = font.plainSubstrByWidth(row.label().getString(), Math.max(10, maxLabel));
            int color = !row.enabled() ? 0xFF6E6875 : sel ? Theme.ACCENT : Theme.TEXT;
            g.drawString(font, label, lx, ry + 2, color, false);
            if (noteW > 0) {
                g.drawString(font, noteText, x + w - bar - 4 - noteW, ry + 2, row.noteColor(), false);
            }
        }
        if (bar > 0) {
            int track = h;
            int thumb = Math.max(10, track * h / (rows.size() * ROW_H));
            int ty = y + (int) ((track - thumb) * (scroll / maxScroll()));
            g.fill(x + w - bar, y, x + w, y + h, Theme.PANEL);
            g.fill(x + w - bar, ty, x + w, ty + thumb, Theme.BORDER);
        }
        g.disableScissor();
    }

    public boolean mouseClicked(double mx, double my) {
        Row<T> row = rowAt(mx, my);
        if (row == null) {
            return isOver(mx, my);
        }
        if (row.enabled()) {
            selected = row.value();
            onPick.accept(row.value());
        }
        return true;
    }

    public boolean mouseScrolled(double mx, double my, double delta) {
        if (!isOver(mx, my)) {
            return false;
        }
        scroll = Mth.clamp(scroll - delta * ROW_H * 2, 0, maxScroll());
        return true;
    }
}
