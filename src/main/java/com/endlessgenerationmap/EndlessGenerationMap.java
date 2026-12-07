package com.endlessgenerationmap;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

/** Add-on for Endless Generation: a map of the dungeon run (M) and a minimap. */
@Mod(EndlessGenerationMap.MOD_ID)
public class EndlessGenerationMap {
    public static final String MOD_ID = "endlessgenerationmap";

    public EndlessGenerationMap() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        MapSync.register();
        MinecraftForge.EVENT_BUS.register(ServerEvents.class);
    }
}
