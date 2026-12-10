package com.manadash;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Reading and changing a player's mana (server side). Other mods can use this to make spells cost mana:
 * {@code if (Mana.tryUse(player, 20)) castSpell();}
 *
 * Mana is kept in the player's Forge data. A player with no mana stored (new, or just respawned) is full.
 */
public final class Mana {
    private static final String KEY = "manadash_mana";
    private static final String SPENT = "manadash_spent"; // game time mana was last spent (for regenDelayTicks)

    private Mana() {}

    public static double max(Player player) {
        return player.getAttributeValue(ManaDash.MAX_MANA.get());
    }

    public static double regenPerSecond(Player player) {
        return player.getAttributeValue(ManaDash.MANA_REGEN.get());
    }

    public static double get(Player player) {
        CompoundTag tag = player.getPersistentData();
        double max = max(player);
        return tag.contains(KEY) ? Math.min(tag.getDouble(KEY), max) : max;
    }

    public static void set(Player player, double amount) {
        player.getPersistentData().putDouble(KEY, Math.max(0, Math.min(amount, max(player))));
    }

    /** Adds (or, if negative, takes away) mana, staying between 0 and max. */
    public static void add(Player player, double amount) {
        set(player, get(player) + amount);
        if (amount < 0) markSpent(player);
    }

    /** Takes {@code amount} mana if the player has that much. Returns false (and takes nothing) if not. */
    public static boolean tryUse(Player player, double amount) {
        if (player.isCreative() || player.isSpectator()) return true;
        double now = get(player);
        if (now < amount) return false;
        set(player, now - amount);
        markSpent(player);
        return true;
    }

    private static void markSpent(Player player) {
        player.getPersistentData().putLong(SPENT, player.level().getGameTime());
    }

    /** Called every tick for each player on the server: regenerates mana. */
    static void tick(ServerPlayer player) {
        double max = max(player), now = get(player);
        if (now >= max) return;
        long spent = player.getPersistentData().getLong(SPENT);
        if (player.level().getGameTime() - spent < Config.REGEN_DELAY.get()) return;
        set(player, now + regenPerSecond(player) / 20.0);
    }
}
