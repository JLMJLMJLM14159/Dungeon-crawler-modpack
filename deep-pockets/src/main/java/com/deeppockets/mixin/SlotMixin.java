package com.deeppockets.mixin;

import com.deeppockets.Storage;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client: the 27 main inventory slots aren't drawn and can't be clicked, in every screen. */
@Mixin(Slot.class)
public abstract class SlotMixin {
    @Shadow @Final public Container container;
    @Shadow public abstract int getContainerSlot();

    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void deeppockets$hide(CallbackInfoReturnable<Boolean> cir) {
        if (container instanceof Inventory inv && inv.player.level().isClientSide()
                && getContainerSlot() >= Storage.MAIN_FIRST && getContainerSlot() <= Storage.MAIN_LAST) {
            cir.setReturnValue(false);
        }
    }
}
