package com.manacharms;

import com.manabar.Mana;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What the active charms do when their key is pressed (server side). */
public final class Abilities {
    public static final int LEAP = 0, SHOCKWAVE = 1, SEEK = 2, BOLT = 3;

    /** Tag on the outline entities the Seeker Ring puts on containers (removed when they expire or the world loads). */
    static final String SEEKER_TAG = "manacharms_seeker";
    /** Seeker outlines still showing: entity id, level, the game time to remove it at. */
    static final List<Outline> OUTLINES = new ArrayList<>();

    record Outline(UUID id, ServerLevel level, long until) {}

    private Abilities() {}

    static void use(ServerPlayer player, int ability) {
        switch (ability) {
            case LEAP -> leap(player);
            case SHOCKWAVE -> shockwave(player);
            case SEEK -> seek(player);
            case BOLT -> bolt(player);
            default -> {}
        }
    }

    /** Can this player use a charm right now (worn, alive, not a spectator, off cooldown)? Doesn't start the cooldown. */
    private static boolean ready(ServerPlayer player, Item charm, String cooldownKey, int cooldown) {
        if (player.isSpectator() || !player.isAlive() || Charms.down(player) || !Charms.wears(player, charm)) return false;
        return CombatRules.offCooldown(player.getPersistentData().contains(cooldownKey), player.level().getGameTime(),
                player.getPersistentData().getLong(cooldownKey), cooldown);
    }

    private static boolean pay(ServerPlayer player, double cost) {
        if (Mana.tryUse(player, cost)) return true;
        player.displayClientMessage(Component.translatable("manacharms.no_mana"), true);
        return false;
    }

    // ---- Leap Ring: a jump in mid-air ----

    static final String AIR_JUMPS = "manacharms_air_jumps";

    private static void leap(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive() || Charms.down(player) || !Charms.wears(player, ManaCharms.LEAP_RING.get())) return;
        if (player.onGround() || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying
                || player.isInWater() || player.isInLava() || player.onClimbable()) return;
        int used = player.getPersistentData().getInt(AIR_JUMPS);
        if (used >= Config.LEAP_JUMPS.get()) return;
        if (!pay(player, Config.LEAP_COST.get())) return;
        player.getPersistentData().putInt(AIR_JUMPS, used + 1);

        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, CombatRules.scale(Config.LEAP_STRENGTH.get(), Charms.power(player, ManaCharms.LEAP_RING.get())), v.z);
        player.hurtMarked = true;
        player.fallDistance = 0;
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.PLAYERS, 0.4f, 1.8f);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 10, 0.3, 0.05, 0.3, 0.01);
        Charms.used(player, ManaCharms.LEAP_RING.get());
    }

    // ---- Bolt Ring: a magic bolt straight ahead ----

    private static final String BOLT_LAST = "manacharms_last_bolt";

    private static void bolt(ServerPlayer player) {
        if (!ready(player, ManaCharms.BOLT_RING.get(), BOLT_LAST, Config.BOLT_COOLDOWN.get())) return;
        if (!pay(player, Config.BOLT_COST.get())) return;
        ServerLevel level = player.serverLevel();
        player.getPersistentData().putLong(BOLT_LAST, level.getGameTime());

        Vec3 from = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 to = from.add(look.scale(Config.BOLT_RANGE.get()));
        // Stop at the first block in the way.
        net.minecraft.world.phys.BlockHitResult wall = level.clip(new net.minecraft.world.level.ClipContext(from, to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS) to = wall.getLocation();
        net.minecraft.world.phys.EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                level, player, from, to, new net.minecraft.world.phys.AABB(from, to).inflate(1),
                e -> e instanceof LivingEntity l && l.isAlive() && !(e instanceof Player) && !e.isAlliedTo(player) && !e.isSpectator());
        if (hit != null) {
            // Where the bolt met the mob (the hit result itself only gives the mob's feet).
            Vec3 start = from, end = to;
            to = hit.getEntity().getBoundingBox().inflate(0.3).clip(start, end).orElse(hit.getEntity().getBoundingBox().getCenter());
            hit.getEntity().hurt(level.damageSources().indirectMagic(player, player),
                    (float) CombatRules.scale(Config.BOLT_DAMAGE.get(), Charms.power(player, ManaCharms.BOLT_RING.get())));
        }

        double length = from.distanceTo(to);
        for (double d = 1; d < length; d += 0.5) {
            Vec3 p = from.add(look.scale(d));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y - 0.2, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 12, 0.2, 0.2, 0.2, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THUNDER,
                SoundSource.PLAYERS, 0.3f, 2.0f);
        Charms.used(player, ManaCharms.BOLT_RING.get());
    }

    // ---- Shockwave Ring: knock back everything around you ----

    private static final String SHOCKWAVE_LAST = "manacharms_last_shockwave";

    private static void shockwave(ServerPlayer player) {
        if (!ready(player, ManaCharms.SHOCKWAVE_RING.get(), SHOCKWAVE_LAST, Config.SHOCKWAVE_COOLDOWN.get())) return;
        if (!pay(player, Config.SHOCKWAVE_COST.get())) return;
        ServerLevel level = player.serverLevel();
        player.getPersistentData().putLong(SHOCKWAVE_LAST, level.getGameTime());

        double r = Config.SHOCKWAVE_RADIUS.get();
        float strength = Config.SHOCKWAVE_STRENGTH.get().floatValue();
        float damage = (float) CombatRules.scale(Config.SHOCKWAVE_DAMAGE.get(), Charms.power(player, ManaCharms.SHOCKWAVE_RING.get()));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r),
                e -> e != player && e.isAlive() && !(e instanceof Player) && !e.isAlliedTo(player)
                        && e.distanceToSqr(player) <= r * r)) {
            if (damage > 0) e.hurt(level.damageSources().indirectMagic(player, player), damage);
            double dx = player.getX() - e.getX(), dz = player.getZ() - e.getZ();
            if (dx * dx + dz * dz < 1e-4) { dx = Math.random() - 0.5; dz = Math.random() - 0.5; }
            e.knockback(strength, dx, dz);
            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.25, 0));
            e.hurtMarked = true;
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 0.6f, 1.6f);
        for (int i = 0; i < 24; i++) {
            double a = i * Mth.TWO_PI / 24;
            level.sendParticles(ParticleTypes.CLOUD, player.getX() + Math.cos(a) * 1.2, player.getY() + 0.2,
                    player.getZ() + Math.sin(a) * 1.2, 0, Math.cos(a), 0.02, Math.sin(a), 0.5);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.5, player.getZ(), 1, 0, 0, 0, 0);
        Charms.used(player, ManaCharms.SHOCKWAVE_RING.get());
    }

    // ---- Seeker Ring: outline nearby mobs and containers through walls ----

    private static final String SEEK_LAST = "manacharms_last_seek";

    private static void seek(ServerPlayer player) {
        if (!ready(player, ManaCharms.SEEKER_RING.get(), SEEK_LAST, Config.SEEKER_COOLDOWN.get())) return;
        if (!pay(player, Config.SEEKER_COST.get())) return;
        ServerLevel level = player.serverLevel();
        player.getPersistentData().putLong(SEEK_LAST, level.getGameTime());

        double r = CombatRules.scale(Config.SEEKER_RADIUS.get(), Charms.power(player, ManaCharms.SEEKER_RING.get()));
        int duration = Config.SEEKER_DURATION.get();
        int mobs = 0, containers = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r),
                e -> e != player && e.isAlive() && e.distanceToSqr(player) <= r * r)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration, 0, false, false), player);
            mobs++;
        }

        if (Config.SEEKER_CONTAINERS.get()) {
            BlockPos c = player.blockPosition();
            int cr = Mth.ceil(r);
            for (int cx = (c.getX() - cr) >> 4; cx <= (c.getX() + cr) >> 4; cx++)
                for (int cz = (c.getZ() - cr) >> 4; cz <= (c.getZ() + cr) >> 4; cz++) {
                    if (!level.hasChunk(cx, cz)) continue;
                    LevelChunk chunk = level.getChunk(cx, cz);
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (!(be instanceof RandomizableContainerBlockEntity)) continue;
                        BlockPos p = be.getBlockPos();
                        if (p.distToCenterSqr(player.position()) > r * r) continue;
                        if (outline(level, p, duration)) containers++;
                    }
                }
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.0f, 1.2f);
        player.displayClientMessage(Component.translatable("manacharms.seeker.found", mobs, containers), true);
        Charms.used(player, ManaCharms.SEEKER_RING.get());
    }

    /**
     * Puts a glowing glass block display just inside the container, so its outline shows through walls. (A chest
     * itself can't be outlined: its model is drawn by a block entity renderer, which a block display doesn't use.)
     */
    private static boolean outline(ServerLevel level, BlockPos pos, int duration) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(Blocks.GLASS.defaultBlockState()));
        tag.putBoolean("Glowing", true);
        tag.putInt("glow_color_override", 0xFFC24A);
        ListTag tags = new ListTag();
        tags.add(net.minecraft.nbt.StringTag.valueOf(SEEKER_TAG));
        tag.put("Tags", tags);
        CompoundTag transformation = new CompoundTag();
        transformation.put("left_rotation", floats(0, 0, 0, 1));
        transformation.put("right_rotation", floats(0, 0, 0, 1));
        transformation.put("translation", floats(0.125f, 0.0625f, 0.125f));
        transformation.put("scale", floats(0.75f, 0.75f, 0.75f));
        tag.put("transformation", transformation);

        Entity display = EntityType.loadEntityRecursive(tag, level, e -> {
            e.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
            return e;
        });
        if (display == null || !level.addFreshEntity(display)) return false;
        OUTLINES.add(new Outline(display.getUUID(), level, level.getGameTime() + duration));
        return true;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }

    /** Removes Seeker outlines that have run out (called every server tick). */
    static void tickOutlines() {
        OUTLINES.removeIf(o -> {
            if (o.level().getGameTime() < o.until()) return false;
            Entity e = o.level().getEntity(o.id());
            if (e != null) e.discard();
            return true;
        });
    }

    static boolean isActiveOutline(UUID id) {
        for (Outline o : OUTLINES) if (o.id().equals(id)) return true;
        return false;
    }
}
