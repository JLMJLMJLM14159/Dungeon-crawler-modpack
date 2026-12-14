package com.baseshop;

import com.baseshop.net.ShopNet;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(BaseShop.MODID)
public final class BaseShop {
    public static final String MODID = "baseshop";

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Block> SHOP_COUNTER = BLOCKS.register("shop_counter",
            () -> new ShopCounterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD)));
    public static final RegistryObject<Item> SHOP_COUNTER_ITEM = ITEMS.register("shop_counter",
            () -> new BlockItem(SHOP_COUNTER.get(), new Item.Properties()));

    public BaseShop() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(BaseShop::onTabs);
        ShopNet.register();
        MinecraftForge.EVENT_BUS.register(Prices.class);
        MinecraftForge.EVENT_BUS.register(BalanceCommand.class);
    }

    private static void onTabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(SHOP_COUNTER_ITEM);
    }
}
