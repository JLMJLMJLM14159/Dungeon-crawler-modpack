package com.sturdyanvils;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Anvils never wear out: using one has no chance to chip, damage or destroy it (vanilla: 12% per use).
 * The Everlasting Seal, put on gear in an anvil, makes it unbreakable.
 */
@Mod(SturdyAnvils.MOD_ID)
public final class SturdyAnvils {
    public static final String MOD_ID = "sturdyanvils";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<Item> SEAL = ITEMS.register("everlasting_seal",
            () -> new Item(new Item.Properties().rarity(Rarity.EPIC)) {
                @Override
                public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                                            java.util.List<net.minecraft.network.chat.Component> tips, net.minecraft.world.item.TooltipFlag flag) {
                    tips.add(net.minecraft.network.chat.Component.translatable("item.sturdyanvils.everlasting_seal.desc")
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });

    public SturdyAnvils() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) e.accept(SEAL);
        });
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onAnvilUse(AnvilRepairEvent event) {
        event.setBreakChance(0f);
    }

    /** Gear on the left, the seal on the right: the gear comes out unbreakable at full durability, for 1 level. */
    @SubscribeEvent
    public void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        if (!event.getRight().is(SEAL.get()) || left.isEmpty()) return;
        boolean unbreakable = left.hasTag() && left.getTag().getBoolean("Unbreakable");
        if (!SealRules.canSeal(left.isDamageableItem(), unbreakable)) {
            event.setCanceled(true);   // no output
            return;
        }
        ItemStack out = left.copy();
        out.setDamageValue(0);
        out.getOrCreateTag().putBoolean("Unbreakable", true);
        if (event.getName() != null && !event.getName().isBlank()
                && !event.getName().equals(left.getHoverName().getString()))
            out.setHoverName(net.minecraft.network.chat.Component.literal(event.getName()));
        event.setOutput(out);
        event.setCost(1);
        event.setMaterialCost(1);
    }
}
