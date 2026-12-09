package com.endlessgenerationmobinfo;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

/**
 * Add-on for Endless Generation: shows which floor a dungeon mob is from, and marks bosses, in TES's display
 * above the mob (and in TES's on-screen box for the mob you're looking at).
 */
@Mod(EndlessGenerationMobInfo.MOD_ID)
public class EndlessGenerationMobInfo {
    public static final String MOD_ID = "endlessgenerationmobinfo";

    public EndlessGenerationMobInfo() {
        MobInfoSync.register();
        MinecraftForge.EVENT_BUS.register(MobInfoSync.class);
    }
}
