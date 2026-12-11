package com.dungeontheme.mixin;

import com.dungeontheme.client.Palette;
import com.dungeontheme.client.ThemedTextures;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Dark menu labels ("Inventory", "Crafting"...) would vanish on the dark panels: make them light. */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsTextMixin {
    @ModifyArg(method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I"),
            index = 3)
    private int dungeontheme$stringColour(String text, float x, float y, int color, boolean shadow, Matrix4f pose,
            MultiBufferSource buffers, Font.DisplayMode mode, int background, int light, boolean bidi) {
        return ThemedTextures.drawingScreen ? Palette.text(color, shadow) : color;
    }

    @ModifyArg(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;FFIZ)I",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"),
            index = 3)
    private int dungeontheme$sequenceColour(FormattedCharSequence text, float x, float y, int color, boolean shadow,
            Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light) {
        return ThemedTextures.drawingScreen ? Palette.text(color, shadow) : color;
    }
}
