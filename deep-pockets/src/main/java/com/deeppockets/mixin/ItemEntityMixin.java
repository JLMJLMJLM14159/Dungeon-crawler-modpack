package com.deeppockets.mixin;

import com.deeppockets.SafeEntities;
import com.deeppockets.core.OwnedDrops;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Owned (Safe) item entities only merge with ones of the same owner; unowned ones only with unowned ones. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "tryToMerge(Lnet/minecraft/world/entity/item/ItemEntity;)V", at = @At("HEAD"), cancellable = true)
    private void deeppockets$merge(ItemEntity other, CallbackInfo ci) {
        if (!OwnedDrops.canMerge(SafeEntities.owner((ItemEntity) (Object) this), SafeEntities.owner(other))) ci.cancel();
    }
}
