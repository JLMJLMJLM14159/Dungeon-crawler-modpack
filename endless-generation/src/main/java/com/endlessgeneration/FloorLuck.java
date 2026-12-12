package com.endlessgeneration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/** Luck for the floor you're on (config lootLuckPerFloor), so deeper floors give better loot. Gone outside a run. */
final class FloorLuck {
    private static final UUID ID = UUID.fromString("4c1e8f2a-7d3b-4e55-9a0c-1f6b2d8e5a71");

    private FloorLuck() {}

    static void apply(ServerPlayer p, double amount) {
        AttributeInstance luck = p.getAttribute(Attributes.LUCK);
        if (luck == null) return;
        AttributeModifier now = luck.getModifier(ID);
        if (now != null && now.getAmount() == amount) return;
        if (now != null) luck.removeModifier(ID);
        if (amount != 0) luck.addTransientModifier(new AttributeModifier(ID, "Endless Generation floor luck", amount,
                AttributeModifier.Operation.ADDITION));
    }
}
