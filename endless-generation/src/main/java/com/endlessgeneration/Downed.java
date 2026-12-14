package com.endlessgeneration;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Party runs: a lethal hit leaves a player downed (crawling, harmless, ignored by mobs) while a run-mate is still up.
 * A run-mate right-clicks them to revive them; otherwise they bleed out after downedSeconds and die as before.
 */
public final class Downed {
    /** Entity tag on downed players, for other mods (e.g. rings that shouldn't work while down). */
    public static final String TAG = "endlessgeneration_downed";
    /** Downed players: the game time they went down. */
    private static final Map<UUID, Long> DOWN = new HashMap<>();

    private Downed() {}

    public static boolean isDown(Player p) {
        return DOWN.containsKey(p.getUUID());
    }

    private static Run runOf(ServerPlayer p) {
        return DungeonData.get(p.getServer()).runs.get(p.getUUID());
    }

    /** Run-mates (not this player) who are online, alive, playing in the dungeon and not down. */
    private static List<ServerPlayer> matesUp(ServerPlayer p, Run run) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID m : run.activeMembers()) {
            if (m.equals(p.getUUID()) || DOWN.containsKey(m)) continue;
            ServerPlayer o = p.getServer().getPlayerList().getPlayer(m);
            if (o != null && o.isAlive() && !o.isSpectator() && o.level().dimension() == EndlessGeneration.DUNGEON) out.add(o);
        }
        return out;
    }

    /** Before anything else sees the death (it's cancelled when the player goes down instead). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Run run = runOf(p);
        boolean playing = run != null && run.isActive(p.getUUID()) && p.level().dimension() == EndlessGeneration.DUNGEON;
        boolean unstoppable = e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!DownRules.goesDown(playing, unstoppable, isDown(p), playing ? matesUp(p, run).size() : 0, Config.DOWNED_SECONDS.get())) {
            clear(p);   // dying for real (bled out, or nobody left to help)
            return;
        }
        e.setCanceled(true);
        p.setHealth(1.0f);
        p.clearFire();
        p.removeAllEffects();
        DOWN.put(p.getUUID(), p.level().getGameTime());
        p.addTag(TAG);
        p.stopUsingItem();
        p.closeContainer();
        effects(p);
        sendPose(p, true);
        for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48), m -> m.getTarget() == p))
            mob.setTarget(null);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 0.6f);
        p.sendSystemMessage(Component.translatable("endlessgeneration.downed.you", Config.DOWNED_SECONDS.get()).withStyle(ChatFormatting.RED));
        for (UUID m : run.members) {
            ServerPlayer o = p.getServer().getPlayerList().getPlayer(m);
            if (o != null && o != p)
                o.sendSystemMessage(Component.translatable("endlessgeneration.downed.mate", p.getDisplayName(), Config.DOWNED_SECONDS.get())
                        .withStyle(ChatFormatting.GOLD));
        }
    }

    private static void effects(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 9, false, false, false));
    }

    /** No longer down (revived, died, or moved to a new floor). */
    public static void clear(ServerPlayer p) {
        if (DOWN.remove(p.getUUID()) == null) return;
        p.removeTag(TAG);
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        p.removeEffect(MobEffects.WEAKNESS);
        p.displayClientMessage(Component.empty(), true);   // the countdown would otherwise linger
        sendPose(p, false);
    }

    private static void sendPose(ServerPlayer p, boolean down) {
        p.setForcedPose(down ? net.minecraft.world.entity.Pose.SWIMMING : null);
        if (p.connection != null) Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.DownedPacket(down));
    }

    // ---------------------------------------------------------------- reviving

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof ServerPlayer target) || !(e.getEntity() instanceof ServerPlayer reviver)) return;
        if (!isDown(target) && !isDown(reviver)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        Run run = runOf(target);
        boolean sameRun = run != null && run == runOf(reviver) && run.isActive(reviver.getUUID());
        if (!DownRules.canRevive(isDown(target), sameRun, isDown(reviver))) return;
        clear(target);
        target.setHealth(Config.REVIVE_HEALTH.get().floatValue());
        target.invulnerableTime = 40;
        target.level().playSound(null, target.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.5f, 1.5f);
        target.sendSystemMessage(Component.translatable("endlessgeneration.downed.revived_by", reviver.getDisplayName()).withStyle(ChatFormatting.GREEN));
        reviver.sendSystemMessage(Component.translatable("endlessgeneration.downed.revived", target.getDisplayName()).withStyle(ChatFormatting.GREEN));
    }

    // ---------------------------------------------------------------- while down

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent e) {
        if (e.getEntity() instanceof Player p && isDown(p) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewTarget() instanceof Player p && isDown(p)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) {
        if (isDown(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem e) {
        if (isDown(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock e) {
        if (isDown(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock e) {
        if (isDown(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteractAt(PlayerInteractEvent.EntityInteractSpecific e) {
        if (isDown(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (isDown(e.getPlayer())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStartUsing(LivingEntityUseItemEvent.Start e) {
        if (e.getEntity() instanceof Player p && isDown(p)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && isDown(p)) {
            p.kill();   // leaving while down counts as bleeding out
        }
    }

    /** Countdown, bleeding out, and everyone down at once (nobody left to help: they all die). */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || DOWN.isEmpty()) return;
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 5 != 0) return;
        int seconds = Config.DOWNED_SECONDS.get();
        List<ServerPlayer> die = new ArrayList<>();
        for (Map.Entry<UUID, Long> d : new ArrayList<>(DOWN.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(d.getKey());
            if (p == null) { DOWN.remove(d.getKey()); continue; }
            Run run = runOf(p);
            if (run == null || !p.isAlive()) { clear(p); continue; }
            long now = p.level().getGameTime();
            if (DownRules.bledOut(d.getValue(), now, seconds) || matesUp(p, run).isEmpty()) { die.add(p); continue; }
            effects(p);
            if (p.getHealth() > 1.0f) p.setHealth(1.0f);
            p.displayClientMessage(Component.translatable("endlessgeneration.downed.bar", DownRules.secondsLeft(d.getValue(), now, seconds))
                    .withStyle(ChatFormatting.RED), true);
        }
        for (ServerPlayer p : die) {
            p.sendSystemMessage(Component.translatable("endlessgeneration.downed.bled_out").withStyle(ChatFormatting.DARK_RED));
            p.kill();   // isDown is still true: it can't go down again
        }
    }
}
