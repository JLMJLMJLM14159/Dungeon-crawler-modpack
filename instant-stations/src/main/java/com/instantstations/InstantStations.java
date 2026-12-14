package com.instantstations;

import com.instantstations.client.BrewScreen;
import com.instantstations.client.CookScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(InstantStations.MOD_ID)
public class InstantStations {
    public static final String MOD_ID = "instantstations";

    public InstantStations() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        Menus.MENUS.register(bus);
        MinecraftForge.EVENT_BUS.register(Clicks.class);
        MinecraftForge.EVENT_BUS.register(Returns.class);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> bus.addListener(Client::setup));
    }

    static final class Client {
        static void setup(FMLClientSetupEvent e) {
            e.enqueueWork(() -> {
                MenuScreens.register(Menus.COOK.get(), CookScreen::new);
                MenuScreens.register(Menus.BREW.get(), BrewScreen::new);
            });
        }
    }
}
