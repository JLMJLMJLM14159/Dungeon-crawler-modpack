package com.dungeonorbs;

import net.minecraft.world.entity.player.Player;

/** The only class that touches Mana Bar; only loaded when it's installed. */
final class ManaBridge {
    private ManaBridge() {}

    static void add(Player p, double amount) {
        com.manabar.Mana.add(p, amount);
    }
}
