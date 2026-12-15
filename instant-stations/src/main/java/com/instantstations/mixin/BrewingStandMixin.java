package com.instantstations.mixin;

import com.instantstations.Brewed;
import com.instantstations.HopperStations;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The brewing stand's own slots (hoppers) brew at once instead of over 20 seconds. */
@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandMixin {
    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private static void instantstations$tick(Level level, BlockPos pos, BlockState state,
                                             BrewingStandBlockEntity be, CallbackInfo ci) {
        HopperStations.brewing(level, pos, state, be);
        ci.cancel();
    }

    /** Brew as soon as a hopper puts something in, so a hopper below only ever finds finished bottles. */
    @Inject(method = "setItem", at = @At("TAIL"))
    private void instantstations$inserted(int slot, ItemStack stack, CallbackInfo ci) {
        BrewingStandBlockEntity self = (BrewingStandBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide) return;
        if (slot < 3) Brewed.clear(self.getPersistentData(), slot);   // a new bottle (brewing marks it again)
        HopperStations.brewing(level, self.getBlockPos(), self.getBlockState(), self);
    }

    /** A hopper below only takes bottles this stand has brewed, not ones still waiting for their ingredient. */
    @Inject(method = "canTakeItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void instantstations$onlyBrewed(int slot, ItemStack stack, Direction dir, CallbackInfoReturnable<Boolean> cir) {
        if (dir == Direction.DOWN && slot < 3)
            cir.setReturnValue(Brewed.is(((BrewingStandBlockEntity) (Object) this).getPersistentData(), slot));
    }
}
