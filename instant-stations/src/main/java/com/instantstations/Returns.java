package com.instantstations;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * On death or logout, a station menu's items go into the player's inventory before anything else happens, instead of
 * vanilla's clearContainer dropping them on the ground (it drops for dead or disconnected players). On logout they
 * are then saved with the player; on death they follow the normal death rules (Deep Pockets included).
 */
public final class Returns {
    private Returns() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof Player p && !p.level().isClientSide) giveBack(p);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        giveBack(e.getEntity());
    }

    static void giveBack(Player p) {
        AbstractContainerMenu menu = p.containerMenu;
        if (!(menu instanceof CookMenu) && !(menu instanceof BrewMenu)) return;
        for (Slot slot : menu.slots) {
            if (slot.container == p.getInventory() || !slot.hasItem()) continue;
            ItemStack s = slot.getItem();
            slot.set(ItemStack.EMPTY);
            p.getInventory().placeItemBackInInventory(s);
        }
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) {
            menu.setCarried(ItemStack.EMPTY);
            p.getInventory().placeItemBackInInventory(carried);
        }
    }
}
