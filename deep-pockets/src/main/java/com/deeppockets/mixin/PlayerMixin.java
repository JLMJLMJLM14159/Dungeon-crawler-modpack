package com.deeppockets.mixin;

import com.deeppockets.SafeEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every pickup (items, arrows, tridents, Truly Modular throws, which override the arrow's own pickup) happens while
 * the player touches the entity: while it's an owned one, what reaches the inventory goes into Safe.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "touch(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"))
    private void deeppockets$touchStart(Entity entity, CallbackInfo ci) {
        if (!((Player) (Object) this).level().isClientSide()) SafeEntities.touching(entity, true);
    }

    @Inject(method = "touch(Lnet/minecraft/world/entity/Entity;)V", at = @At("RETURN"))
    private void deeppockets$touchEnd(Entity entity, CallbackInfo ci) {
        SafeEntities.touching(entity, false);
    }
}
