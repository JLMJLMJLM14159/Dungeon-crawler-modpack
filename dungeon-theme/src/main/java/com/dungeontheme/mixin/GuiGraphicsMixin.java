package com.dungeontheme.mixin;

import com.dungeontheme.client.ThemedTextures;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Every textured blit ends in one of the two innerBlit methods: swap in the dark copy there. */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    @ModifyVariable(method = {
            "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V",
            "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V"
    }, at = @At("HEAD"), argsOnly = true)
    private ResourceLocation dungeontheme$swap(ResourceLocation texture) {
        return ThemedTextures.swap(texture);
    }
}
