package com.exactspawn.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla puts a player with no bed somewhere random within spawnRadius of the world spawn, on the
 * highest block of that column (so a roof, even one made of barriers, wins). This replaces that with
 * the exact spawn block, facing the spawn angle, only moving up if the player would be inside blocks.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin extends Player {
    private ServerPlayerMixin(Level level, BlockPos pos, float yRot, GameProfile profile) {
        super(level, pos, yRot, profile);
    }

    @Inject(method = "fudgeSpawnLocation", at = @At("HEAD"), cancellable = true)
    private void exactspawn$exactSpawn(ServerLevel level, CallbackInfo ci) {
        BlockPos spawn = level.getSharedSpawnPos();
        this.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, level.getSharedSpawnAngle(), 0.0F);
        while (!level.noCollision(this) && this.getY() < level.getMaxBuildHeight() - 1) {
            this.setPos(this.getX(), this.getY() + 1.0D, this.getZ());
        }
        ci.cancel();
    }
}
