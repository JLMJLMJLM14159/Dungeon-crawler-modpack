package com.personalworkbench.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import smartin.miapi.blocks.ModularWorkBenchEntity;

import java.util.function.Consumer;

/**
 * Truly Modular's table pushes its stored item into every menu open on it whenever it syncs (for example when another
 * player opens it). The table stores nothing now, so that push would empty everyone else's menu: it's skipped. The
 * block update itself still happens.
 */
@Mixin(value = ModularWorkBenchEntity.class, remap = false)
public abstract class WorkBenchEntityMixin {
    @Redirect(method = "saveAndSync", require = 1,
            at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V"))
    private void personalworkbench$noPushIntoMenus(java.util.List<?> handlers, Consumer<?> action) {}
}
