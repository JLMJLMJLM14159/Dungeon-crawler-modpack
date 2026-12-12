package com.endlessgeneration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;

/** Full health, hunger and mana. Used when entering the dungeon, going down a floor and going home. */
public final class Refill {
    private static boolean manaLooked;
    private static Method manaMax, manaSet;

    private Refill() {}

    public static void apply(ServerPlayer player) {
        if (!Config.REFILL.get() || !player.isAlive()) return;
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0f);
        player.clearFire();
        refillMana(player);
    }

    /** Mana Bar is optional: found by name so Endless Generation works (and builds) without it. */
    private static void refillMana(Player player) {
        if (!manaLooked) {
            manaLooked = true;
            try {
                Class<?> mana = Class.forName("com.manabar.Mana");
                manaMax = mana.getMethod("max", Player.class);
                manaSet = mana.getMethod("set", Player.class, double.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                manaMax = null;
            }
        }
        if (manaMax == null) return;
        try {
            manaSet.invoke(null, player, manaMax.invoke(null, player));
        } catch (ReflectiveOperationException e) {
            EndlessGeneration.LOGGER.warn("Could not refill mana", e);
        }
    }
}
