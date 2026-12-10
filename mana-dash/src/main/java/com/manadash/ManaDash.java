package com.manadash;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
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
 * Mana Dash: every player has a mana bar (max mana and regeneration are attributes, so gear can raise them), and the
 * Dash Charm (a Curios charm) lets them spend mana to dash.
 */
@Mod(ManaDash.MOD_ID)
public class ManaDash {
    public static final String MOD_ID = "manadash";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(ForgeRegistries.ATTRIBUTES, MOD_ID);

    /** Most mana a player can have. The base value comes from the server config (maxMana). */
    public static final RegistryObject<Attribute> MAX_MANA = ATTRIBUTES.register("max_mana",
            () -> new RangedAttribute("attribute.manadash.max_mana", 100, 0, 100000).setSyncable(true));
    /** Mana regained per second. The base value comes from the server config (manaRegen). */
    public static final RegistryObject<Attribute> MANA_REGEN = ATTRIBUTES.register("mana_regen",
            () -> new RangedAttribute("attribute.manadash.mana_regen", 10, 0, 100000).setSyncable(true));

    public static final RegistryObject<Item> DASH_CHARM = ITEMS.register("dash_charm",
            () -> new DashCharmItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public ManaDash() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        ATTRIBUTES.register(modBus);
        modBus.addListener(ManaDash::addAttributes);
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Network::register));
        modBus.addListener(ManaDash::creativeTab);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        MinecraftForge.EVENT_BUS.register(ManaEvents.class);
    }

    private static void addAttributes(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, MAX_MANA.get());
        event.add(EntityType.PLAYER, MANA_REGEN.get());
    }

    private static void creativeTab(net.minecraftforge.event.BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(DASH_CHARM);
    }
}
