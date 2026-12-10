package com.manabar;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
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
 * Mana Bar: every player has mana, shown as a bar above the hunger bar. Max mana and regeneration are attributes,
 * so gear can raise them. Other mods spend it through {@link Mana}; commands and datapacks through /mana.
 */
@Mod(ManaBar.MOD_ID)
public class ManaBar {
    public static final String MOD_ID = "manabar";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(ForgeRegistries.ATTRIBUTES, MOD_ID);

    /** Most mana a player can have. The base value comes from the server config (maxMana). */
    public static final RegistryObject<Attribute> MAX_MANA = ATTRIBUTES.register("max_mana",
            () -> new RangedAttribute("attribute.manabar.max_mana", 100, 0, 100000).setSyncable(true));
    /** Mana regained per second. The base value comes from the server config (manaRegen). */
    public static final RegistryObject<Attribute> MANA_REGEN = ATTRIBUTES.register("mana_regen",
            () -> new RangedAttribute("attribute.manabar.mana_regen", 10, 0, 100000).setSyncable(true));

    public ManaBar() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ATTRIBUTES.register(modBus);
        modBus.addListener(ManaBar::addAttributes);
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Network::register));
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        MinecraftForge.EVENT_BUS.register(ManaEvents.class);
    }

    private static void addAttributes(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, MAX_MANA.get());
        event.add(EntityType.PLAYER, MANA_REGEN.get());
    }
}
