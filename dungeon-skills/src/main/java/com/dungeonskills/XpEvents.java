package com.dungeonskills;

import com.dungeonskills.core.Picks;
import com.dungeonskills.core.Xp;
import com.dungeonskills.rewards.ProjectileDamageReward;
import com.dungeonskills.rewards.WeaponAttributeReward;
import com.dungeonskills.rewards.XpBonusReward;
import com.endlessgeneration.Run;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Locale;

/** XP for the temporary trees from kills and hits in a run, and weapon bonuses following the main hand. */
public final class XpEvents {
    private XpEvents() {}

    /** Kills level the class tree, for everyone still in the run. A floor boss is worth 10×. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim instanceof Player || !(e.getSource().getEntity() instanceof ServerPlayer killer)) return;
        Run run = Eg.run(killer);
        if (run == null) return;
        boolean boss = Eg.isBoss(run, victim.getUUID());
        for (ServerPlayer m : Eg.activeMembers(killer, run)) {
            Picks.Choice c = Trees.choice(m);
            if (c.cls() == null) continue;
            Trees.addXp(m, c.cls().name().toLowerCase(Locale.ROOT), Xp.kill(victim.getMaxHealth(), boss, XpBonusReward.bonus(m)));
        }
    }

    /** Hits level the subclass tree, if they're the subclass's kind (melee, ranged or magic). */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent e) {
        LivingEntity victim = e.getEntity();
        DamageSource s = e.getSource();
        if (victim instanceof Player || !(s.getEntity() instanceof ServerPlayer attacker)) return;
        if (!Eg.inRun(attacker)) return;
        Picks.Choice c = Trees.choice(attacker);
        if (c.sub() == null) return;
        Xp.Kind kind = Xp.classify(s.is(DamageTypes.PLAYER_ATTACK), s.is(DamageTypeTags.IS_PROJECTILE),
                s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC), s.getDirectEntity() == attacker);
        if (kind != Xp.kindFor(c.sub())) return;
        Trees.addXp(attacker, c.sub().name().toLowerCase(Locale.ROOT),
                Xp.damage(e.getAmount(), victim.getHealth(), XpBonusReward.bonus(attacker)));
    }

    @SubscribeEvent
    public static void onEquipment(LivingEquipmentChangeEvent e) {
        if (e.getSlot() == EquipmentSlot.MAINHAND && e.getEntity() instanceof ServerPlayer p) WeaponAttributeReward.applyAll(p);
    }

    /** Also every half second, for changes the equipment event misses (a weapon's modules edited in hand). */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 10 == 0)
            WeaponAttributeReward.applyAll(p);
    }

    /** Archer bow and crossbow skills: arrows don't use attack damage, so raise their own damage as they're shot. */
    @SubscribeEvent
    public static void onArrow(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || e.getLevel().isClientSide() || !(e.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer p)) return;
        double bonus = ProjectileDamageReward.bonus(p);
        if (bonus > 0) arrow.setBaseDamage(arrow.getBaseDamage() * (1 + bonus));
    }
}
