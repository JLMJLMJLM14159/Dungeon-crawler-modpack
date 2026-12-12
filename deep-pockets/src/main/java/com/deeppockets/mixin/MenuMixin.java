package com.deeppockets.mixin;

import com.deeppockets.Storage;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerMenu.class)
public abstract class MenuMixin {
    @Shadow @Final public NonNullList<Slot> slots;

    /**
     * A quick-move into the player's inventory (shift-click out of a chest, Truly Modular handing back materials): the
     * hidden main slots it would fill aren't there, so it goes into storage, topping up matching hotbar stacks first.
     * Moves that only target the hotbar (out of storage, onto the hotbar) are left alone.
     */
    @Inject(method = "moveItemStackTo", at = @At("HEAD"), cancellable = true)
    private void deeppockets$move(ItemStack stack, int start, int end, boolean reverse, CallbackInfoReturnable<Boolean> cir) {
        if (stack.isEmpty()) return;
        for (int i = Math.max(0, start); i < end && i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (slot.container instanceof Inventory inv
                    && slot.getContainerSlot() >= Storage.MAIN_FIRST && slot.getContainerSlot() <= Storage.MAIN_LAST) {
                if (inv.player instanceof ServerPlayer p) Storage.receive(p, stack);
                else stack.setCount(0);   // the client's guess: the server's storage sync and slot updates show the result
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
