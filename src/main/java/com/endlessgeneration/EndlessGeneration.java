package com.endlessgeneration;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.common.MinecraftForge;
import org.slf4j.Logger;

@Mod(EndlessGeneration.MOD_ID)
public class EndlessGeneration {
    public static final String MOD_ID = "endlessgeneration";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** The dungeon dimension, defined in data/endlessgeneration/dimension/dungeon.json. */
    public static final ResourceKey<Level> DUNGEON =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MOD_ID, "dungeon"));

    public EndlessGeneration() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        WeightedReplaceProcessor.PROCESSORS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(DungeonEvents.class);
        MapSync.register();
    }
}
