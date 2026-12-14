package com.endlessgenerationmap;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

/** Add-on for Endless Generation: a map of the dungeon run (M) and a minimap. */
@Mod(EndlessGenerationMap.MOD_ID)
public class EndlessGenerationMap {
    public static final String MOD_ID = "endlessgenerationmap";
    public static final net.minecraftforge.registries.DeferredRegister<net.minecraft.world.item.Item> ITEMS =
            net.minecraftforge.registries.DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.ITEMS, MOD_ID);
    public static final net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item> SEEKERS_CIRCLET =
            ITEMS.register("seekers_circlet", () -> new SeekersCirclet(new net.minecraft.world.item.Item.Properties()
                    .stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final net.minecraftforge.registries.DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>> LOOT_MODIFIERS =
            net.minecraftforge.registries.DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MOD_ID);
    static {
        LOOT_MODIFIERS.register("seekers_circlet", () -> CircletLoot.CODEC);
    }

    public EndlessGenerationMap() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        var modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        LOOT_MODIFIERS.register(modBus);
        modBus.addListener((net.minecraftforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(SEEKERS_CIRCLET);
        });
        MapSync.register();
        MinecraftForge.EVENT_BUS.register(ServerEvents.class);
    }
}
