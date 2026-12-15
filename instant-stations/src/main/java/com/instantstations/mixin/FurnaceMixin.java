package com.instantstations.mixin;

import com.instantstations.HopperStations;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The furnace's own slots (hoppers) cook at once instead of over time. */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceMixin {
    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private static void instantstations$tick(Level level, BlockPos pos, BlockState state,
                                             AbstractFurnaceBlockEntity be, CallbackInfo ci) {
        HopperStations.furnace(level, pos, state, be);
        ci.cancel();
    }

    /** Cook as soon as a hopper puts something in, so a hopper below only ever finds finished items. */
    @Inject(method = "setItem", at = @At("TAIL"))
    private void instantstations$inserted(int slot, ItemStack stack, CallbackInfo ci) {
        AbstractFurnaceBlockEntity self = (AbstractFurnaceBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level != null && !level.isClientSide) HopperStations.furnace(level, self.getBlockPos(), self.getBlockState(), self);
    }
}
