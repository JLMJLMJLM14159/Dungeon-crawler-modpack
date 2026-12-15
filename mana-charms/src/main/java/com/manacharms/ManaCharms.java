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
    public static final DeferredRegister<net.minecraft.world.level.storage.loot.functions.LootItemFunctionType> LOOT_FUNCTIONS =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, MOD_ID);
    public static final RegistryObject<net.minecraft.world.level.storage.loot.functions.LootItemFunctionType> SET_CHARM =
            LOOT_FUNCTIONS.register("set_charm", () -> new net.minecraft.world.level.storage.loot.functions.LootItemFunctionType(
                    new SetCharmFunction.Serializer()));
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final String DASH_KEY = "key.manacharms.dash_key";
    public static final String SHOCKWAVE_KEY = "key.manacharms.shockwave_key";
    public static final String SEEK_KEY = "key.manacharms.seek_key";
    public static final String BOLT_KEY = "key.manacharms.bolt_key";

    /** The modular ring (band + stone) and charm (necklace + stone). */
    public static final RegistryObject<Item> RING = ITEMS.register("ring", () -> modular("ring", true));
    public static final RegistryObject<Item> CHARM = ITEMS.register("charm", () -> modular("charm", false));

    /** Truly Modular must know the item before models load, so it is listed the moment it is made. */
    private static ModularCharmItem modular(String name, boolean ring) {
        ModularCharmItem item = new ModularCharmItem(ring);
        smartin.miapi.registries.RegistryInventory.modularItems.registerWithoutRegistrar(
                new net.minecraft.resources.ResourceLocation(MOD_ID, name), item);
        return item;
    }

    public static final RegistryObject<Item> DASH_RING = ring("dash_ring", Rarity.UNCOMMON, Config.DASH_COST,
            CharmItem.key(DASH_KEY), null);
    public static final RegistryObject<Item> SHOCKWAVE_RING = ring("shockwave_ring", Rarity.RARE, Config.SHOCKWAVE_COST,
            CharmItem.key(SHOCKWAVE_KEY), null);
    public static final RegistryObject<Item> SEEKER_RING = ring("seeker_ring", Rarity.UNCOMMON, Config.SEEKER_COST,
            CharmItem.key(SEEK_KEY), null);
    public static final RegistryObject<Item> BLOODTHIRST_RING = ring("bloodthirst_ring", Rarity.RARE, null,
            CharmItem.values(() -> Config.v(Config.BLOODTHIRST_MANA)), null);
    public static final RegistryObject<Item> MENDING_RING = ring("mending_ring", Rarity.RARE, null,
            CharmItem.values(() -> Config.v(Config.MENDING_COST)), null);
    public static final RegistryObject<Item> EMBER_RING = ring("ember_ring", Rarity.UNCOMMON, Config.EMBER_COST,
            CharmItem.values(() -> Config.v(Config.EMBER_SECONDS)), null);
    public static final RegistryObject<Item> FROST_RING = ring("frost_ring", Rarity.UNCOMMON, Config.FROST_COST,
            CharmItem.values(() -> Config.v(Config.FROST_TICKS) / 20.0), null);
    public static final RegistryObject<Item> VAMPIRE_RING = ring("vampire_ring", Rarity.RARE, Config.VAMPIRE_COST,
            CharmItem.values(() -> Math.round(Config.v(Config.VAMPIRE_FRACTION) * 100)), null);
    public static final RegistryObject<Item> THORNS_RING = ring("thorns_ring", Rarity.UNCOMMON, Config.THORNS_COST,
            CharmItem.values(() -> Config.v(Config.THORNS_DAMAGE)), null);
    public static final RegistryObject<Item> LAST_STAND_RING = ring("last_stand_ring", Rarity.RARE, Config.LAST_STAND_COST,
            CharmItem.values(() -> Math.round(Config.v(Config.LAST_STAND_THRESHOLD) * 100),
                    () -> Config.v(Config.LAST_STAND_TICKS) / 20.0, () -> Config.v(Config.LAST_STAND_COOLDOWN) / 20.0), null);
    public static final RegistryObject<Item> BOLT_RING = ring("bolt_ring", Rarity.RARE, Config.BOLT_COST,
            CharmItem.key(BOLT_KEY), null);
    public static final RegistryObject<Item> MANA_CRYSTAL = charm("mana_crystal", Rarity.UNCOMMON, null, CharmItem.none(),
            (uuid, p, b) -> b.put(ManaBar.MAX_MANA.get(), new AttributeModifier(uuid, "Mana Crystal",
                    CombatRules.scale(Config.v(Config.CRYSTAL_MANA), p), AttributeModifier.Operation.ADDITION)));
    public static final RegistryObject<Item> FLOWING_CHARM = charm("flowing_charm", Rarity.UNCOMMON, null, CharmItem.none(),
            (uuid, p, b) -> b.put(ManaBar.MANA_REGEN.get(), new AttributeModifier(uuid, "Flowing Charm",
                    CombatRules.scale(Config.v(Config.FLOWING_REGEN), p), AttributeModifier.Operation.MULTIPLY_BASE)));
    public static final RegistryObject<Item> GLASS_CHARM = charm("glass_charm", Rarity.EPIC, null, CharmItem.none(),
            (uuid, p, b) -> {
                b.put(ManaBar.MAX_MANA.get(), new AttributeModifier(uuid, "Glass Charm",
                        (Config.v(Config.GLASS_MANA) - 1) * Math.max(1.0, p), AttributeModifier.Operation.MULTIPLY_TOTAL));
                b.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid, "Glass Charm",
                        Config.v(Config.GLASS_HEALTH) - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
            });

    public static final RegistryObject<Item> STRENGTH_CHARM = charm("strength_charm", Rarity.UNCOMMON, null,
            CharmItem.values(() -> Config.v(Config.STRENGTH_DAMAGE)),
            (uuid, p, b) -> b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(uuid, "Strength Charm",
                    CombatRules.scale(Config.v(Config.STRENGTH_DAMAGE), p), AttributeModifier.Operation.ADDITION)));
    public static final RegistryObject<Item> VITALITY_CHARM = charm("vitality_charm", Rarity.UNCOMMON, null,
            CharmItem.values(() -> Config.v(Config.VITALITY_HEALTH) / 2),
            (uuid, p, b) -> b.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid, "Vitality Charm",
                    CombatRules.scale(Config.v(Config.VITALITY_HEALTH), p), AttributeModifier.Operation.ADDITION)));
    public static final RegistryObject<Item> GUARDIAN_CHARM = charm("guardian_charm", Rarity.UNCOMMON, null,
            CharmItem.values(() -> Config.v(Config.GUARDIAN_ARMOR), () -> Config.v(Config.GUARDIAN_TOUGHNESS)),
            (uuid, p, b) -> {
                b.put(Attributes.ARMOR, new AttributeModifier(uuid, "Guardian Charm",
                        CombatRules.scale(Config.v(Config.GUARDIAN_ARMOR), p), AttributeModifier.Operation.ADDITION));
                b.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(uuid, "Guardian Charm",
                        CombatRules.scale(Config.v(Config.GUARDIAN_TOUGHNESS), p), AttributeModifier.Operation.ADDITION));
            });
    public static final RegistryObject<Item> MARKSMAN_CHARM = charm("marksman_charm", Rarity.UNCOMMON, null,
            CharmItem.values(() -> Math.round(Config.v(Config.MARKSMAN_BONUS) * 100)), null);
    public static final RegistryObject<Item> BERSERKER_CHARM = charm("berserker_charm", Rarity.EPIC, null,
            CharmItem.values(() -> Math.round(Config.v(Config.BERSERKER_DAMAGE) * 100), () -> Config.v(Config.BERSERKER_HEALTH) / 2),
            (uuid, p, b) -> {
                b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(uuid, "Berserker Charm",
                        CombatRules.scale(Config.v(Config.BERSERKER_DAMAGE), p), AttributeModifier.Operation.MULTIPLY_BASE));
                b.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid, "Berserker Charm",
                        -Config.v(Config.BERSERKER_HEALTH), AttributeModifier.Operation.ADDITION));
            });

    /** A ring (Curios ring slot): the active charms. */
    private static RegistryObject<Item> ring(String name, Rarity rarity, @Nullable ForgeConfigSpec.DoubleValue cost,
            Supplier<Object[]> args, @Nullable CharmItem.Modifiers attributes) {
        return ITEMS.register(name, () -> new CharmItem(new Item.Properties().stacksTo(1).rarity(rarity), "ring", cost, args, attributes));
    }

    /** A charm (Curios charm slot): the passive ones. */
    private static RegistryObject<Item> charm(String name, Rarity rarity, @Nullable ForgeConfigSpec.DoubleValue cost,
            Supplier<Object[]> args, @Nullable CharmItem.Modifiers attributes) {
        return ITEMS.register(name, () -> new CharmItem(new Item.Properties().stacksTo(1).rarity(rarity), "charm", cost, args, attributes));
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("charms", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.manacharms"))
            .icon(() -> new ItemStack(RING.get()))
            .displayItems((params, out) -> {
                // Old one-per-effect items are hidden: they turn into modular ones. Minecraft throws on a stack
                // added twice, which happens if Truly Modular's modules aren't loaded yet (make() is then bare).
                java.util.List<ItemStack> shown = new java.util.ArrayList<>();
                for (Effect effect : Effect.values()) {
                    try {
                        shown.add(ModularCharms.make(effect, "iron"));
                    } catch (RuntimeException ignored) {
                    }
                }
                shown.add(new ItemStack(RING.get()));
                shown.add(new ItemStack(CHARM.get()));
                java.util.List<ItemStack> added = new java.util.ArrayList<>();
                for (ItemStack s : shown) {
                    if (added.stream().noneMatch(a -> ItemStack.isSameItemSameTags(a, s))) {
                        added.add(s);
                        out.accept(s);
                    }
                }
            })
            .build());

    public ManaCharms() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        TABS.register(modBus);
        LOOT_FUNCTIONS.register(modBus);
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            Network.register();
            // Truly Modular finds the item a module makes ("itemId") in its own list of modular items.
        }));
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        MinecraftForge.EVENT_BUS.register(CharmEvents.class);
        MinecraftForge.EVENT_BUS.register(CombatEvents.class);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.RegisterCommandsEvent e) -> CharmCommand.register(e.getDispatcher()));
    }
}
