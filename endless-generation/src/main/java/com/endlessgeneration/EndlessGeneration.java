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

    /**
     * Saved on every dungeon mob (in its Forge persistent data) for add-ons to read:
     * the floor it was spawned on (int), and whether it is that floor's boss (boolean).
     */
    public static final String MOB_FLOOR = MOD_ID + "_floor";
    public static final String MOB_BOSS = MOD_ID + "_boss";
    /** Persistent-data boolean on mobs that came from a mob spawner. */
    public static final String MOB_SPAWNER = MOD_ID + "_spawner";
    /** The seed of the floor the mob belongs to (long). Used to remove mobs left over from floors that are gone. */
    public static final String MOB_RUN = MOD_ID + "_run";
    /** On dungeon mobs: how many players the run had when the mob was made (party-size difficulty). */
    public static final String MOB_PLAYERS = MOD_ID + "_players";
    /** On dungeon mobs whose max health hit the cap: the share of each hit they take (see PartyScaling.damageTaken). */
    public static final String MOB_DAMAGE_TAKEN = MOD_ID + "_damage_taken";

    public EndlessGeneration() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        WeightedReplaceProcessor.PROCESSORS.register(modBus);
        ModItems.ITEMS.register(modBus);
        modBus.addListener(ModItems::addToTabs);
        MinecraftForge.EVENT_BUS.register(DungeonEvents.class);
        MinecraftForge.EVENT_BUS.register(Downed.class);
        Net.register();
        CuriosKeep.register(DungeonEvents::keepingInventory);
    }
}
