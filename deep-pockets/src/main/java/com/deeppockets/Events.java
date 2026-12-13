package com.deeppockets;

import com.deeppockets.core.Routes.Section;
import com.deeppockets.core.StackList;
import com.deeppockets.net.Net;
import com.deeppockets.net.SyncPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingGetProjectileEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class Events {
    private Events() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) Storage.sweep(p);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        settleProjectiles(e.getServer());
        Storage.flush(e.getServer());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        // A run-mate used a strongbox while this player was away: only counts if the run is still going.
        PocketsData all = PocketsData.get(p.getServer());
        if (all.pending.take(p.getUUID())) {
            all.setDirty();
            if (Runs.inRun(p)) Storage.promote(p);
        }
        // A run that ended while this player was away (without beating the floor): half of its finds are kept.
        if (!Runs.inRun(p) && !PocketsData.of(p).temp.entries().isEmpty()) Storage.wipe(p);
        Storage.sweep(p);
        Storage.changed(p);   // sorts what was saved before pockets were sorted
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), SyncPacket.of(p));
    }

    /** After Endless Generation gives back what a player had when they died in a run: not the temporary items. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClone(PlayerEvent.Clone e) {
        if (e.isWasDeath() && Runs.egLoaded() && EgBridge.DIED.remove(e.getEntity().getUUID())) Storage.removeMarked(e.getEntity());
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (e.getEntity() instanceof Player) e.getDrops().removeIf(item -> Marks.isMarked(item.getItem()));
    }

    /** When each player last right-clicked a container filled from a loot table in safeLootTables (a reward). */
    static final com.deeppockets.core.RewardClicks REWARD_CLICKS = new com.deeppockets.core.RewardClicks();

    /** The menu each player has open from a reward chest (its container id). */
    private static final java.util.Map<java.util.UUID, Integer> REWARD_MENU = new java.util.HashMap<>();

    /** Whether this open menu came from a reward chest (safeLootTables). */
    public static boolean isRewardMenu(ServerPlayer p, net.minecraft.world.inventory.AbstractContainerMenu menu) {
        Integer id = REWARD_MENU.get(p.getUUID());
        return id != null && id == menu.containerId;
    }

    /** Whether what the player is getting right now comes out of a reward chest (its menu, or Quick Loot on it). */
    public static boolean fromReward(ServerPlayer p) {
        return isRewardMenu(p, p.containerMenu) || REWARD_CLICKS.fresh(p.getUUID(), p.level().getGameTime());
    }

    /**
     * Read the loot table before opening: a vanilla chest forgets it as soon as it's opened. First, and even when
     * cancelled, since Quick Loot cancels the click it empties a chest with.
     */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST, receiveCanceled = true)
    public static void onRightClickBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        net.minecraft.world.level.block.entity.BlockEntity be = p.level().getBlockEntity(e.getPos());
        String table = be == null ? "" : be.saveWithoutMetadata().getString("LootTable");
        REWARD_CLICKS.clicked(p.getUUID(), p.level().getGameTime(),
                !table.isEmpty() && Config.SAFE_LOOT_TABLES.get().contains(table));
    }

    /** In a run, everything in a chest (or barrel, or anything like it) in the dungeon is what you found there. */
    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !Runs.inRun(p)) return;
        if (REWARD_CLICKS.fresh(p.getUUID(), p.level().getGameTime())) {   // a reward chest: its items are Safe
            REWARD_MENU.put(p.getUUID(), e.getContainer().containerId);
            return;
        }
        REWARD_MENU.remove(p.getUUID());
        for (Slot s : e.getContainer().slots) {
            if (isLoot(s.container) && s.hasItem() && !Marks.isMarked(s.getItem())) {
                Marks.mark(s.getItem());
                s.setChanged();
            }
        }
    }

    private static boolean isLoot(Container c) {
        return !(c instanceof Inventory) && !(c instanceof PlayerEnderChestContainer) && !(c instanceof CraftingContainer)
                && !(c instanceof ResultContainer) && !(c instanceof SimpleContainer sc && sc.getContainerSize() == 0);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        if (Marks.isMarked(e.getItemStack()))
            e.getToolTip().add(1, Component.translatable("deeppockets.temporary").withStyle(ChatFormatting.RED));
    }

    // ------------------------------------------------------------------ bows and crossbows

    /** Arrows lent to a bow from storage this tick: what's used is taken out of storage at the end of the tick. */
    private record Lent(ServerPlayer player, Section section, ItemStack key, ItemStack stack, int count) {}

    private static final List<Lent> LENT = new ArrayList<>();

    /** Bows and crossbows also find arrows (fireworks, ...) in storage, not just on the hotbar. */
    @SubscribeEvent
    public static void onProjectile(LivingGetProjectileEvent e) {
        if (!e.getProjectileItemStack().isEmpty() || !(e.getEntity() instanceof Player player)
                || !(e.getProjectileWeaponItemStack().getItem() instanceof ProjectileWeaponItem weapon)) return;
        Predicate<ItemStack> ok = weapon.getAllSupportedProjectiles();
        if (player.level().isClientSide()) {   // only to know a bow can be drawn
            for (ClientPockets.Entry en : ClientPockets.safe)
                if (ok.test(en.key())) {
                    e.setProjectileItemStack(en.key().copyWithCount((int) Math.min(en.count(), en.key().getMaxStackSize())));
                    return;
                }
            return;
        }
        if (!(player instanceof ServerPlayer p)) return;
        Pockets pk = PocketsData.of(p);
        for (Section sec : new Section[]{Section.SAFE}) {   // temporary arrows can't be used until they're safe
            for (StackList.Entry<ItemStack> en : pk.get(sec).entries()) {
                if (!ok.test(en.key())) continue;
                int n = (int) Math.min(en.count(), en.key().getMaxStackSize());
                ItemStack lent = en.key().copyWithCount(n);
                LENT.add(new Lent(p, sec, en.key(), lent, n));
                e.setProjectileItemStack(lent);
                return;
            }
        }
    }

    private static void settleProjectiles(net.minecraft.server.MinecraftServer server) {
        if (LENT.isEmpty()) return;
        for (Lent l : LENT) {
            int used = l.count() - l.stack().getCount();
            if (used <= 0) continue;
            StackList<ItemStack> list = PocketsData.of(l.player()).get(l.section());
            int i = Storage.find(list, -1, l.key());
            if (i >= 0) {
                list.take(i, used);
                Storage.changed(l.player());
            }
        }
        LENT.clear();
    }
}
