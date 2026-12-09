package com.maxenchanting.mixin;

import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The enchanting table works out its three costs from the bookshelf power around it (15 is the most that counts).
 * This passes at least 15, so every table acts as if it were fully surrounded: the bottom option is level 30.
 */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
    @ModifyArg(method = {"lambda$slotsChanged$0", "m_39483_"}, // dev name, and the SRG name used outside dev
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentCost(Lnet/minecraft/util/RandomSource;IILnet/minecraft/world/item/ItemStack;)I"),
            index = 2)
    private int maxenchanting$fullPower(int power) {
        return Math.max(power, 15);
    }
}
