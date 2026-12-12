package com.deeppockets;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The client's copy of its own storage (sent by the server whenever it changes). No client-only classes here. */
public final class ClientPockets {
    public record Entry(ItemStack key, long count) {}

    public static List<Entry> safe = new ArrayList<>();
    public static List<Entry> temp = new ArrayList<>();
    public static boolean inRun;

    private ClientPockets() {}
}
