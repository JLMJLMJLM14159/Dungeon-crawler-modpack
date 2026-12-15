package com.lockedblocks.mixin;

import com.lockedblocks.LockedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fire doesn't burn locked blocks away. (tryCatchFire is Forge's own method, so its name isn't remapped.) */
@Mixin(FireBlock.class)
public abstract class FireBlockMixin {
    @Inject(method = "tryCatchFire", remap = false, at = @At("HEAD"), cancellable = true)
    private void lockedblocks$noBurning(Level level, BlockPos pos, int chance, RandomSource random, int age,
                                        Direction face, CallbackInfo ci) {
        if (!LockedBlocks.fireMayBurn(level, pos)) ci.cancel();
    }
}
