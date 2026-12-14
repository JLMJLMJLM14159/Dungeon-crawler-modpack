package com.manacharms.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;

/** A worn ring did its thing (a dash, a bolt, a Last Stand...): posted on the server after it worked. */
public class CharmUsedEvent extends Event {
    private final ServerPlayer player;
    private final ItemStack stack;

    public CharmUsedEvent(ServerPlayer player, ItemStack stack) {
        this.player = player;
        this.stack = stack;
    }

    public ServerPlayer getPlayer() { return player; }

    public ItemStack getStack() { return stack; }
}
