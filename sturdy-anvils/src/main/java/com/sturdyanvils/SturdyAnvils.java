package com.sturdyanvils;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Anvils never wear out: using one has no chance to chip, damage or destroy it (vanilla: 12% per use). */
@Mod(SturdyAnvils.MOD_ID)
public final class SturdyAnvils {
    public static final String MOD_ID = "sturdyanvils";

    public SturdyAnvils() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onAnvilUse(AnvilRepairEvent event) {
        event.setBreakChance(0f);
    }
}
