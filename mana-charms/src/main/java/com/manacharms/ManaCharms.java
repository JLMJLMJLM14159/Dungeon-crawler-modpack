package com.manacharms;

import com.google.common.collect.ImmutableMultimap;
import com.manabar.ManaBar;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.Nullable;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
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
 * Mana Charms: Curios rings and charms that use Mana Bar's mana. Rings (the active ones) are in the manacharms:rings
 * item tag, which makes them fit Curios' ring slot; charms (the passive ones) are in manacharms:charms (charm slot).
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

    public static final String DASH_KEY = "key.manacharms.dash_key";
    public static final String SHOCKWAVE_KEY = "key.manacharms.shockwave_key";
    public static final String SEEK_KEY = "key.manacharms.seek_key";

    public static final RegistryObject<Item> DASH_RING = ring("dash_ring", Rarity.UNCOMMON, Config.DASH_COST,
            CharmItem.key(DASH_KEY), null);
    public static final RegistryObject<Item> LEAP_RING = ring("leap_ring", Rarity.UNCOMMON, Config.LEAP_COST,
            CharmItem.key("key.jump"), null);
    public static final RegistryObject<Item> SHOCKWAVE_RING = ring("shockwave_ring", Rarity.RARE, Config.SHOCKWAVE_COST,
            CharmItem.key(SHOCKWAVE_KEY), null);
    public static final RegistryObject<Item> SEEKER_RING = ring("seeker_ring", Rarity.UNCOMMON, Config.SEEKER_COST,
            CharmItem.key(SEEK_KEY), null);
    public static final RegistryObject<Item> BLOODTHIRST_RING = ring("bloodthirst_ring", Rarity.RARE, null,
            CharmItem.values(() -> Config.v(Config.BLOODTHIRST_MANA)), null);
    public static final RegistryObject<Item> MENDING_RING = ring("mending_ring", Rarity.RARE, null,
            CharmItem.values(() -> Config.v(Config.MENDING_COST)), null);
    public static final RegistryObject<Item> MANA_CRYSTAL = charm("mana_crystal", Rarity.UNCOMMON, null, CharmItem.none(),
            (uuid, b) -> b.put(ManaBar.MAX_MANA.get(), new AttributeModifier(uuid, "Mana Crystal",
                    Config.v(Config.CRYSTAL_MANA), AttributeModifier.Operation.ADDITION)));
    public static final RegistryObject<Item> FLOWING_CHARM = charm("flowing_charm", Rarity.UNCOMMON, null, CharmItem.none(),
            (uuid, b) -> b.put(ManaBar.MANA_REGEN.get(), new AttributeModifier(uuid, "Flowing Charm",
                    Config.v(Config.FLOWING_REGEN), AttributeModifier.Operation.MULTIPLY_BASE)));
    public static final RegistryObject<Item> GLASS_CHARM = charm("glass_charm", Rarity.EPIC, null, CharmItem.none(),
            (uuid, b) -> {
                b.put(ManaBar.MAX_MANA.get(), new AttributeModifier(uuid, "Glass Charm",
                        Config.v(Config.GLASS_MANA) - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
                b.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid, "Glass Charm",
                        Config.v(Config.GLASS_HEALTH) - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
            });

    /** A ring (Curios ring slot): the active charms. */
    private static RegistryObject<Item> ring(String name, Rarity rarity, @Nullable ForgeConfigSpec.DoubleValue cost,
            Supplier<Object[]> args, @Nullable BiConsumer<UUID, ImmutableMultimap.Builder<Attribute, AttributeModifier>> attributes) {
        return ITEMS.register(name, () -> new CharmItem(new Item.Properties().stacksTo(1).rarity(rarity), "ring", cost, args, attributes));
    }

    /** A charm (Curios charm slot): the passive ones. */
    private static RegistryObject<Item> charm(String name, Rarity rarity, @Nullable ForgeConfigSpec.DoubleValue cost,
            Supplier<Object[]> args, @Nullable BiConsumer<UUID, ImmutableMultimap.Builder<Attribute, AttributeModifier>> attributes) {
        return ITEMS.register(name, () -> new CharmItem(new Item.Properties().stacksTo(1).rarity(rarity), "charm", cost, args, attributes));
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("charms", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.manacharms"))
            .icon(() -> new ItemStack(DASH_RING.get()))
            .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get())))
            .build());

    public ManaCharms() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Network::register));
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        MinecraftForge.EVENT_BUS.register(CharmEvents.class);
    }
}
