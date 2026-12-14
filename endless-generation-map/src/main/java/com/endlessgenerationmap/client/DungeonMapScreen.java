package com.endlessgenerationmap.client;

import com.endlessgenerationmap.ClientConfig;
import com.endlessgenerationmap.MapSync;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Full-screen dungeon map. Drag to move around, scroll to zoom, M or Esc to close. */
public class DungeonMapScreen extends Screen {
    private static final String[] TYPE_KEYS = {"start", "corridor", "room", "loot", "rest", "boss", "exit"};
    private static float zoom = 16; // remembered between openings

    private double centreX, centreZ;
    private boolean follow = true;
    private Button minimapButton;

    public DungeonMapScreen() {
        super(Component.translatable("endlessgenerationmap.map.title"));
    }

    @Override
    protected void init() {
        int y = height - 26;
        addRenderableWidget(Button.builder(Component.translatable("endlessgenerationmap.map.centre"), b -> follow = true)
                .bounds(width / 2 - 154, y, 100, 20).build());
        minimapButton = addRenderableWidget(Button.builder(minimapLabel(), b -> {
            ClientConfig.SHOW_MINIMAP.set(!ClientConfig.SHOW_MINIMAP.get());
            ClientConfig.SHOW_MINIMAP.save();
            b.setMessage(minimapLabel());
        }).bounds(width / 2 - 50, y, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(width / 2 + 54, y, 100, 20).build());
    }

    private static Component minimapLabel() {
        return Component.translatable("endlessgenerationmap.map.minimap",
                ClientConfig.SHOW_MINIMAP.get() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Override
    public void tick() {
        if (!ClientMap.available()) onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        LocalPlayer p = minecraft.player;
        if (p == null) return;
        double px = Mth.lerp(partialTick, p.xo, p.getX()), pz = Mth.lerp(partialTick, p.zo, p.getZ());
        if (follow) {
            centreX = px / 16;
            centreZ = pz / 16;
        }
        int top = 30, bottom = height - 50;
        MapRenderer.draw(g, ClientMap.get(), 8, top, width - 16, bottom - top, centreX, centreZ, zoom, px, pz, p.getYRot(),
                ClientMap.mates(), ClientMap.boss(), false);

        g.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        MapSync.MapRoom room = ClientMap.currentRoom();
        Component info = Component.translatable("endlessgenerationmap.map.info", ClientMap.get().floor(),
                room == null ? "?" : room.depth(), ClientMap.deepest());
        g.drawCenteredString(font, info, width / 2, 18, 0xA0A0A0);

        // Legend, in two rows so it fits on narrow windows.
        int n = TYPE_KEYS.length + 1, perRow = (n + 1) / 2;
        int[] widths = new int[n];
        Component[] labels = new Component[n];
        for (int i = 0; i < n; i++) {
            labels[i] = Component.translatable("endlessgenerationmap.map.type." + (i < TYPE_KEYS.length ? TYPE_KEYS[i] : "unexplored"));
            widths[i] = 12 + font.width(labels[i]) + 10;
        }
        for (int row = 0; row * perRow < n; row++) {
            int from = row * perRow, to = Math.min(n, from + perRow), total = 0;
            for (int i = from; i < to; i++) total += widths[i];
            int x = (width - total) / 2, y = bottom + 3 + row * 11;
            for (int i = from; i < to; i++) {
                int colour = i < TYPE_KEYS.length ? MapRenderer.TYPE_COLOURS[i] : MapRenderer.UNEXPLORED;
                g.fill(x, y, x + 8, y + 8, colour);
                g.drawString(font, labels[i], x + 12, y, 0xFFFFFF, false);
                x += widths[i];
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (button == 0 && mouseY > 30 && mouseY < height - 50) {
            follow = false;
            centreX -= dx / zoom;
            centreZ -= dy / zoom;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        zoom = Mth.clamp(zoom * (delta > 0 ? 1.25f : 0.8f), 4, 48);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientMap.MAP_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
