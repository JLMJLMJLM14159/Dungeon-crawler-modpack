package com.personalworkbench;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import smartin.miapi.client.gui.crafting.CraftingScreenHandler;

/** Gets the workbench item back to its player. Only registered when Truly Modular is installed. */
public final class GiveBack {
    private GiveBack() {}

    /** Into the inventory (dropped at their feet if full); dropped if they are dead or gone, like vanilla menus. */
    public static void give(Player p, ItemStack item) {
        boolean gone = !p.isAlive() || (p instanceof ServerPlayer sp && sp.hasDisconnected());
        if (gone) p.drop(item, false);
        else p.getInventory().placeItemBackInInventory(item);
    }

    /** On death or logout the item goes into the inventory first, so it's saved or handled with the rest. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof Player p && !p.level().isClientSide) takeOut(p);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        takeOut(e.getEntity());
    }

    static void takeOut(Player p) {
        if (!(p.containerMenu instanceof CraftingScreenHandler menu) || menu.inventory == null) return;
        if (menu instanceof HasHandover h) h.personalworkbench$handover().finish();
        ItemStack item = menu.inventory.getItem(0);
        if (!item.isEmpty()) {
            menu.inventory.setItem(0, ItemStack.EMPTY);
            p.getInventory().placeItemBackInInventory(item);
        }
    }
}
