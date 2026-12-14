package com.instantstations.client;

import com.instantstations.CookMenu;
import com.instantstations.InstantStations;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class CookScreen extends AbstractContainerScreen<CookMenu> {
    private static final ResourceLocation COOK = new ResourceLocation(InstantStations.MOD_ID, "textures/gui/cook.png");
    private static final ResourceLocation CAMPFIRE = new ResourceLocation(InstantStations.MOD_ID, "textures/gui/campfire.png");

    public CookScreen(CookMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        if (menu.kind.usesFuel() && isHovering(71, 36, 14, 14, mouseX, mouseY))
            g.renderTooltip(font, Component.translatable("instantstations.fire", menu.fire()), mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.blit(menu.kind.usesFuel() ? COOK : CAMPFIRE, x, y, 0, 0, imageWidth, imageHeight);
        if (menu.kind.usesFuel() && menu.fire() > 0) g.blit(COOK, x + 71, y + 36, 176, 0, 14, 14);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        if (menu.kind.usesFuel()) {
            String n = String.valueOf(menu.fire());
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.drawString(font, n, 86 - font.width(n), 43, 0xFFFFFF, true);
            g.pose().popPose();
        }
    }
}
