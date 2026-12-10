package com.manacharms;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

/**
 * Mana Charms: Curios charms that spend Mana Bar's mana. Every charm is in the manacharms:charms item tag, which
 * makes it fit Curios' charm slot.
 *
 * Adding a charm: register it here (a {@link CharmItem}), add it to data/manacharms/tags/items/charms.json, and give
 * it a model, texture and lang entries.
 */
@Mod(ManaCharms.MOD_ID)
public class ManaCharms {
    public static final String MOD_ID = "manacharms";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<Item> DASH_CHARM = ITEMS.register("dash_charm",
            () -> new CharmItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Config.DASH_COST, "key.manacharms.dash_key"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("charms", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.manacharms"))
            .icon(() -> new ItemStack(DASH_CHARM.get()))
            .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get())))
            .build());

    public ManaCharms() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Network::register));
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }
}
