package com.manacharms;

import com.manabar.Mana;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** The combat rings and charms that act when something gets hurt (server side). */
public final class CombatEvents {
    /** Persistent-data key: game time the Last Stand Ring last triggered. */
    static final String LAST_STAND = "manacharms_last_stand";

    private CombatEvents() {}

    private static boolean magic(DamageSource source) {
        return source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.THORNS);
    }

    /** Persistent-data keys: the game time of the player's last swing, and the mob it was at. */
    static final String SWING_TICK = "manacharms_swing_tick", SWING_TARGET = "manacharms_swing_target";

    /** Remember what the player swung at, so the mobs a sweep catches don't set off the on-hit rings. */
    @SubscribeEvent
    public static void swing(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getPersistentData().putLong(SWING_TICK, player.level().getGameTime());
        player.getPersistentData().putInt(SWING_TARGET, event.getTarget().getId());
    }

    /** The player who landed this melee hit on {@code target} (not a sweep), or null if it isn't one. */
    private static ServerPlayer meleeAttacker(DamageSource source, LivingEntity target) {
        boolean player = source.getEntity() instanceof ServerPlayer;
        if (!CombatRules.melee(player, source.getDirectEntity() == source.getEntity(), magic(source))) return null;
        ServerPlayer attacker = (ServerPlayer) source.getEntity();
        var data = attacker.getPersistentData();
        boolean main = CombatRules.mainTarget(attacker.level().getGameTime(), data.contains(SWING_TICK) ? data.getLong(SWING_TICK) : Long.MIN_VALUE,
                data.getInt(SWING_TARGET) == target.getId());
        return main && attacker != target ? attacker : null;
    }

    /** Before armour: damage bonuses. */
    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        DamageSource source = event.getSource();
        // Marksman Charm: anything you shoot or throw (arrows, tridents, thrown weapons) does more damage.
        if (source.getDirectEntity() instanceof Projectile projectile && !magic(source)
                && projectile.getOwner() instanceof ServerPlayer shooter && Charms.wears(shooter, ManaCharms.MARKSMAN_CHARM.get()))
            event.setAmount(CombatRules.marksman(event.getAmount(),
                    CombatRules.scale(Config.MARKSMAN_BONUS.get(), Charms.power(shooter, ManaCharms.MARKSMAN_CHARM.get()))));
    }

    /** On-hit effects, last (so a hit another mod cancels, or a shield blocks, doesn't get them). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHit(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || !CombatRules.landed(event.getAmount())) return;
        ServerPlayer attacker = meleeAttacker(event.getSource(), target);
        if (attacker == null) return;
        // Ember Ring: set it on fire (fire-immune mobs aren't worth the mana).
        if (!target.fireImmune() && Charms.wears(attacker, ManaCharms.EMBER_RING.get())
                && Mana.tryUse(attacker, Config.EMBER_COST.get()))
            target.setSecondsOnFire(CombatRules.scale(Config.EMBER_SECONDS.get(), Charms.power(attacker, ManaCharms.EMBER_RING.get())));
        // Frost Ring: slow it.
        if (Charms.wears(attacker, ManaCharms.FROST_RING.get()) && Mana.tryUse(attacker, Config.FROST_COST.get()))
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    CombatRules.scale(Config.FROST_TICKS.get(), Charms.power(attacker, ManaCharms.FROST_RING.get())),
                    Config.FROST_LEVEL.get() - 1), attacker);
    }

    /** After armour: what the hit actually did. */
    @SubscribeEvent
    public static void damage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        DamageSource source = event.getSource();
        float amount = event.getAmount();

        // Vampire Ring: heal a share of the melee damage dealt.
        ServerPlayer attacker = meleeAttacker(source, target);
        if (attacker != null && Charms.wears(attacker, ManaCharms.VAMPIRE_RING.get())) {
            float heal = CombatRules.vampireHeal(amount, target.getHealth(),
                    CombatRules.scale(Config.VAMPIRE_FRACTION.get(), Charms.power(attacker, ManaCharms.VAMPIRE_RING.get())));
            if (heal > 0 && attacker.getHealth() < attacker.getMaxHealth() && Mana.tryUse(attacker, Config.VAMPIRE_COST.get()))
                attacker.heal(heal);
        }

        if (!(target instanceof ServerPlayer player) || amount <= 0) return;
        // Thorns Ring: hurt back whatever hit you.
        LivingEntity hitter = source.getEntity() instanceof LivingEntity l ? l : null;
        if (CombatRules.thorns(hitter != null, hitter == player, magic(source))
                && Charms.wears(player, ManaCharms.THORNS_RING.get()) && Mana.tryUse(player, Config.THORNS_COST.get()))
            hitter.hurt(player.level().damageSources().indirectMagic(player, player),
                    (float) CombatRules.scale(Config.THORNS_DAMAGE.get(), Charms.power(player, ManaCharms.THORNS_RING.get())));

        // Last Stand Ring: a burst of Resistance and Regeneration when a hit leaves you low.
        if (Charms.wears(player, ManaCharms.LAST_STAND_RING.get())) {
            long now = player.level().getGameTime();
            boolean ready = CombatRules.offCooldown(player.getPersistentData().contains(LAST_STAND), now,
                    player.getPersistentData().getLong(LAST_STAND), Config.LAST_STAND_COOLDOWN.get());
            if (CombatRules.lastStand(player.getHealth() - amount, player.getMaxHealth(), Config.LAST_STAND_THRESHOLD.get(), ready)
                    && Mana.tryUse(player, Config.LAST_STAND_COST.get())) {
                int ticks = CombatRules.scale(Config.LAST_STAND_TICKS.get(), Charms.power(player, ManaCharms.LAST_STAND_RING.get()));
                int level = Config.LAST_STAND_LEVEL.get() - 1;
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, level));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, level));
                player.getPersistentData().putLong(LAST_STAND, now);
                player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.5f, 1.4f);
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("manacharms.last_stand"), true);
                Charms.used(player, ManaCharms.LAST_STAND_RING.get());
            }
        }
    }
}
