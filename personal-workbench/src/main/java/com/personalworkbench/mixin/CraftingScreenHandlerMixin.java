package com.personalworkbench.mixin;

import net.minecraft.world.Container;
import com.personalworkbench.GiveBack;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import smartin.miapi.blocks.ModularWorkBenchEntity;
import smartin.miapi.client.gui.crafting.CraftingScreenHandler;

/**
 * The workbench menu keeps its item in its own slot only. Truly Modular also copies it into the table (and loads the
 * table's copy into every new menu), which makes the table one slot shared by everyone who opens it. Here the table's
 * slot always reads as "the same as mine" and writes to it do nothing.
 */
@Mixin(value = CraftingScreenHandler.class, remap = false)
public abstract class CraftingScreenHandlerMixin {
    @Shadow public Container inventory;
    @Shadow public Inventory playerInventory;
    @Shadow public ModularWorkBenchEntity blockEntity;
    @Shadow public abstract boolean notClient();

    @Redirect(method = {"*", "<init>*"}, require = 2,
            at = @At(value = "INVOKE", target = "Lsmartin/miapi/blocks/ModularWorkBenchEntity;getItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack personalworkbench$ownItem(ModularWorkBenchEntity table) {
        return inventory == null ? ItemStack.EMPTY : inventory.getItem(0);
    }

    @Redirect(method = "*", require = 1,
            at = @At(value = "INVOKE", target = "Lsmartin/miapi/blocks/ModularWorkBenchEntity;setItem(Lnet/minecraft/world/item/ItemStack;)V"))
    private void personalworkbench$noSharedWrite(ModularWorkBenchEntity table, ItemStack stack) {}

    @Redirect(method = "*", require = 1,
            at = @At(value = "INVOKE", target = "Lsmartin/miapi/blocks/ModularWorkBenchEntity;saveAndSync()V"))
    private void personalworkbench$noSync(ModularWorkBenchEntity table) {}

    /**
     * Truly Modular never returns the item slot (slot 0) on close, because it expected the item to stay in the table.
     * It doesn't any more, so it goes back to the player here, before Truly Modular's own close code runs.
     */
    @Inject(method = {"removed", "m_6877_"}, require = 1, at = @At("HEAD"))
    private void personalworkbench$giveBackOnClose(Player player, CallbackInfo ci) {
        if (inventory == null || !notClient()) return;
        ItemStack item = inventory.getItem(0);
        if (item.isEmpty()) return;
        inventory.setItem(0, ItemStack.EMPTY);
        GiveBack.give(player, item);
    }

    /** An item left in the table from before this mod goes to whoever opens it next. */
    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lsmartin/miapi/blocks/ModularWorkBenchEntity;Lnet/minecraft/world/inventory/ContainerLevelAccess;Lnet/minecraft/world/inventory/ContainerData;)V",
            at = @At("TAIL"))
    private void personalworkbench$handOverOldItem(CallbackInfo ci) {
        if (blockEntity == null || playerInventory == null || !notClient()) return;
        ItemStack old = blockEntity.getItem();
        if (old.isEmpty()) return;
        blockEntity.setItem(ItemStack.EMPTY);
        blockEntity.saveAndSync();
        playerInventory.placeItemBackInInventory(old.copy());
    }
}
