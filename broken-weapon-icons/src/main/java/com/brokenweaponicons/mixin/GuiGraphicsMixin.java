package com.brokenweaponicons.mixin;

import com.brokenweaponicons.BrokenStacks;
import com.brokenweaponicons.BrokenWeaponIcons;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In menus: draw the weapon a broken item holds, then a crack over it. */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    @Unique
    private static final ResourceLocation brokenweaponicons$CRACK =
            new ResourceLocation(BrokenWeaponIcons.MOD_ID, "textures/gui/crack.png");

    @ModifyVariable(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At("HEAD"), argsOnly = true)
    private ItemStack brokenweaponicons$unwrap(ItemStack stack) {
        return BrokenStacks.unwrap(stack);
    }

    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void brokenweaponicons$crack(Font font, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        if (!BrokenStacks.isBroken(stack)) return;
        GuiGraphics self = (GuiGraphics) (Object) this;
        self.pose().pushPose();
        self.pose().translate(0, 0, 200);   // above the item
        self.blit(brokenweaponicons$CRACK, x, y, 0, 0, 16, 16, 16, 16);
        self.pose().popPose();
    }
}
