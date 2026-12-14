package com.deeppockets;

import com.deeppockets.net.Net;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(DeepPockets.MOD_ID)
public final class DeepPockets {
    public static final String MOD_ID = "deeppockets";
    public static final Logger LOGGER = LoggerFactory.getLogger("Deep Pockets");

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<Block> STRONGBOX = BLOCKS.register("strongbox",
            () -> new Strongbox(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).noLootTable()));
    public static final RegistryObject<Item> STRONGBOX_ITEM = ITEMS.register("strongbox",
            () -> new BlockItem(STRONGBOX.get(), new Item.Properties()));
    public static final RegistryObject<Block> LOCKBOX = BLOCKS.register("lockbox",
            () -> new Lockbox(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).noLootTable()));
    public static final RegistryObject<Item> LOCKBOX_ITEM = ITEMS.register("lockbox",
            () -> new BlockItem(LOCKBOX.get(), new Item.Properties()));

    public static final RegistryObject<Block> SAFE_CHEST = BLOCKS.register("safe_chest",
            () -> new SafeChest(BlockBehaviour.Properties.of().mapColor(MapColor.EMERALD).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).noLootTable().noOcclusion()));
    public static final RegistryObject<Item> SAFE_CHEST_ITEM = ITEMS.register("safe_chest",
            () -> new BlockItem(SAFE_CHEST.get(), new Item.Properties()));
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<SafeChestBlockEntity>> SAFE_CHEST_BE =
            BLOCK_ENTITIES.register("safe_chest", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(SafeChestBlockEntity::new, SAFE_CHEST.get()).build(null));

    public DeepPockets() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, Config.SPEC);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) { e.accept(STRONGBOX_ITEM); e.accept(LOCKBOX_ITEM); e.accept(SAFE_CHEST_ITEM); }
        });
        Net.register();
        MinecraftForge.EVENT_BUS.register(Events.class);
        MinecraftForge.EVENT_BUS.register(SafeEntities.class);
        CuriosTemp.register();
        if (Runs.egLoaded()) MinecraftForge.EVENT_BUS.register(EgBridge.class);
        if (FMLEnvironment.dist == Dist.CLIENT) MinecraftForge.EVENT_BUS.register(com.deeppockets.client.PocketsPanel.class);
    }
}
