package com.manacharms;

import com.manabar.Mana;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** The passive charms, and upkeep for the active ones (server side). */
public final class CharmEvents {
    private CharmEvents() {}

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;

        // Leap Ring: mid-air jumps come back when you land (or swim/climb).
        if ((player.onGround() || player.isInWater() || player.onClimbable())
                && player.getPersistentData().getInt(Abilities.AIR_JUMPS) != 0)
            player.getPersistentData().putInt(Abilities.AIR_JUMPS, 0);

        // Glass Charm: halving max health doesn't lower your current health by itself.
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());

        // Mending Ring: once a second, repair the main-hand item while mana is above the threshold.
        if (player.tickCount % 20 == 0 && Charms.wears(player, ManaCharms.MENDING_RING.get())) mend(player);
    }

    private static void mend(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || !stack.isDamageableItem() || !stack.isDamaged()) return;
        double max = Mana.max(player);
        int points = Math.min(CombatRules.scale(Config.MENDING_RATE.get(), Charms.power(player, ManaCharms.MENDING_RING.get())), stack.getDamageValue());
        double cost = points * Config.MENDING_COST.get();
        if (!player.isCreative() && Mana.get(player) - cost < max * Config.MENDING_MIN_MANA.get()) return;
        if (!Mana.tryUse(player, cost)) return;
        stack.setDamageValue(stack.getDamageValue() - points);
    }

    /** Bloodthirst Ring: a kill gives mana. */
    @SubscribeEvent
    public static void kill(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity()
                && Charms.wears(player, ManaCharms.BLOODTHIRST_RING.get()))
            Mana.add(player, CombatRules.scale(Config.BLOODTHIRST_MANA.get(), Charms.power(player, ManaCharms.BLOODTHIRST_RING.get())));
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !Abilities.OUTLINES.isEmpty()) Abilities.tickOutlines();
    }

    /** Seeker outlines left over from a crash or a chunk that unloaded before they ran out are removed on load. */
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Display)) return;
        if (event.getEntity().getTags().contains(Abilities.SEEKER_TAG) && !event.loadedFromDisk()) return;
        if (event.getEntity().getTags().contains(Abilities.SEEKER_TAG)
                && !Abilities.isActiveOutline(event.getEntity().getUUID()))
            event.setCanceled(true);
    }
}
