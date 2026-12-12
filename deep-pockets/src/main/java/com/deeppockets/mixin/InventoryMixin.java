package com.deeppockets.mixin;

import com.deeppockets.ClientPockets;
import com.deeppockets.Storage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(Inventory.class)
public abstract class InventoryMixin {
    @Shadow @Final public Player player;

    /** Picking up, /give, and mods that "add to the inventory": into storage (after topping up hotbar stacks). */
    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void deeppockets$add(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot != -1 || stack.isEmpty() || !(player instanceof ServerPlayer p)) return;
        Storage.pickup(p, stack);
        cir.setReturnValue(true);
    }

    /**
     * Items handed back when a menu closes (a crafting grid, Truly Modular's leftover materials): into storage, keeping
     * whether they were Safe or Temporary, instead of into empty hotbar slots.
     */
    @Inject(method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;Z)V", at = @At("HEAD"), cancellable = true)
    private void deeppockets$giveBack(ItemStack stack, boolean sendPacket, CallbackInfo ci) {
        if (stack.isEmpty() || !(player instanceof ServerPlayer p)) return;
        Storage.putAway(p, stack.copy());
        stack.setCount(0);
        ci.cancel();
    }

    /** The recipe book (client side) counts what's in storage, so it shows what you can craft. */
    @Inject(method = "fillStackedContents", at = @At("TAIL"))
    private void deeppockets$count(StackedContents contents, CallbackInfo ci) {
        if (!player.level().isClientSide()) return;   // the server takes them out of storage instead (ServerPlaceRecipeMixin)
        for (List<ClientPockets.Entry> list : List.of(ClientPockets.safe, ClientPockets.temp)) {
            for (ClientPockets.Entry e : list) {
                ItemStack k = e.key();
                if (k.isDamaged() || k.isEnchanted() || k.hasCustomHoverName()) continue;
                contents.accountStack(k.copyWithCount((int) Math.min(e.count(), 1_000_000)), Integer.MAX_VALUE);
            }
        }
    }
}
