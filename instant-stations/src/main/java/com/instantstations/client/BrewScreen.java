package com.instantstations.client;

import com.instantstations.BrewMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class BrewScreen extends AbstractContainerScreen<BrewMenu> {
    private static final ResourceLocation TEX = new ResourceLocation("textures/gui/container/brewing_stand.png");

    public BrewScreen(BrewMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        if (isHovering(17, 35, 42, 14, mouseX, mouseY))
            g.renderTooltip(font, Component.translatable("instantstations.brews", menu.brews()), mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.blit(TEX, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int l = Mth.clamp((18 * menu.brews() + 20 - 1) / 20, 0, 18);
        if (l > 0) g.blit(TEX, leftPos + 60, topPos + 44, 176, 29, l, 4);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        String n = String.valueOf(menu.brews());
        g.drawString(font, n, 25 - font.width(n) / 2, 38, 0xFFFFFF, true);
    }
}
