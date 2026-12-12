package com.endlessgeneration;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, EndlessGeneration.MOD_ID);
    public static final RegistryObject<Item> WAYSTONE = ITEMS.register("waystone",
            () -> new WaystoneItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    private ModItems() {}

    static void addToTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(WAYSTONE);
    }
}
