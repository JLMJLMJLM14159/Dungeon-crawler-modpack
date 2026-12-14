package com.instantstations;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class Menus {
    private Menus() {}

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, InstantStations.MOD_ID);

    public static final RegistryObject<MenuType<CookMenu>> COOK = MENUS.register("cook",
            () -> IForgeMenuType.create(CookMenu::new));

    public static final RegistryObject<MenuType<BrewMenu>> BREW = MENUS.register("brew",
            () -> IForgeMenuType.create(BrewMenu::new));
}
