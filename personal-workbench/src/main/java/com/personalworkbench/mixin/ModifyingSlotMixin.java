package com.personalworkbench.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import smartin.miapi.blocks.ModularWorkBenchEntity;

/** The menu's item slot doesn't copy what the player puts in into the table either. */
@Mixin(targets = "smartin.miapi.client.gui.crafting.CraftingScreenHandler$ModifyingSlot", remap = false)
public abstract class ModifyingSlotMixin {
    @Redirect(method = "*", require = 1,
            at = @At(value = "INVOKE", target = "Lsmartin/miapi/blocks/ModularWorkBenchEntity;setItem(Lnet/minecraft/world/item/ItemStack;)V"))
    private void personalworkbench$noSharedWrite(ModularWorkBenchEntity table, ItemStack stack) {}

    @Redirect(method = "*", require = 1,
            at = @At(value = "INVOKE", target = "Lsmartin/miapi/blocks/ModularWorkBenchEntity;saveAndSync()V"))
    private void personalworkbench$noSync(ModularWorkBenchEntity table) {}
}
