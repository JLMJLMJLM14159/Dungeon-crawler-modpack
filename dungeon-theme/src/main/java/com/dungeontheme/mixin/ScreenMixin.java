package com.dungeontheme.mixin;

import com.dungeontheme.Config;
import com.dungeontheme.client.ThemedTextures;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks the time a screen is drawing, so only menus (not the HUD or the world) get the dark look. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void dungeontheme$start(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        ThemedTextures.drawingScreen = Config.enabled() && !dungeontheme$skipped(self);
    }

    @Inject(method = "renderWithTooltip", at = @At("TAIL"))
    private void dungeontheme$end(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ThemedTextures.drawingScreen = false;
    }

    /** Books and signs keep their paper and wood (LecternScreen is a BookViewScreen). */
    private static boolean dungeontheme$skipped(Screen screen) {
        return screen instanceof BookViewScreen
                || screen instanceof BookEditScreen
                || screen instanceof AbstractSignEditScreen
                || Config.skipScreen(screen);
    }
}
