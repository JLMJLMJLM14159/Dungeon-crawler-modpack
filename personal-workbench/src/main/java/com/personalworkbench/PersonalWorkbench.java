package com.personalworkbench;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** The work happens in the mixins on Truly Modular's workbench menu, plus giving items back on death and logout. */
@Mod(PersonalWorkbench.MOD_ID)
public class PersonalWorkbench {
    public static final String MOD_ID = "personalworkbench";

    public PersonalWorkbench() {
        if (ModList.get().isLoaded("miapi")) MinecraftForge.EVENT_BUS.register(GiveBack.class);
    }
}
