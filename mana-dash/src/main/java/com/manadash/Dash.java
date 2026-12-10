package com.manadash;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.CuriosApi;

/** The Dash Charm's dash (server side). */
public final class Dash {
    private static final String LAST = "manadash_last_dash";

    private Dash() {}

    public static boolean wearsCharm(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player).map(h -> h.isEquipped(ManaDash.DASH_CHARM.get())).orElse(false);
    }

    static void tryDash(ServerPlayer player, float forward, float strafe) {
        if (player.isSpectator() || player.isPassenger() || player.isFallFlying() || player.isSleeping()
                || !player.isAlive() || !wearsCharm(player)) return;
        if (!Config.DASH_IN_AIR.get() && !player.onGround()) return;
        long now = player.level().getGameTime();
        if (now - player.getPersistentData().getLong(LAST) < Config.DASH_COOLDOWN.get()) return;
        if (!Mana.tryUse(player, Config.DASH_COST.get())) {
            player.displayClientMessage(Component.translatable("manadash.dash.no_mana"), true);
            return;
        }
        player.getPersistentData().putLong(LAST, now);

        // Direction from the movement keys, relative to where the player faces (no keys = straight ahead).
        forward = Mth.clamp(forward, -1, 1);
        strafe = Mth.clamp(strafe, -1, 1);
        if (Math.abs(forward) < 0.01f && Math.abs(strafe) < 0.01f) forward = 1;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        Vec3 dir = new Vec3(strafe * cos - forward * sin, 0, forward * cos + strafe * sin).normalize();

        double strength = Config.DASH_STRENGTH.get();
        Vec3 old = player.getDeltaMovement();
        double y = player.onGround() ? Config.DASH_LIFT.get() : Math.max(old.y, 0.0);
        player.setDeltaMovement(dir.x * strength, y, dir.z * strength);
        player.hurtMarked = true; // sends the new motion to the client
        player.fallDistance = 0;
        int inv = Config.DASH_INVULNERABLE.get();
        if (inv > 0) player.invulnerableTime = Math.max(player.invulnerableTime, 10 + inv); // hits only land while it is 10 or less

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_FLAP,
                SoundSource.PLAYERS, 0.8f, 1.6f);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.3, player.getZ(), 8,
                0.3, 0.1, 0.3, 0.02);
    }
}
