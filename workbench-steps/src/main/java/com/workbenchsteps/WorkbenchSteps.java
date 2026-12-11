package com.workbenchsteps;

import com.workbenchsteps.client.StepsScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLEnvironment;
import smartin.miapi.client.gui.crafting.CraftingScreen;

/**
 * Workbench Steps: swaps Truly Modular's Modular Workbench screen for {@link StepsScreen}. Only the screen changes;
 * the workbench's menu, slots, packets and server checks are still Truly Modular's.
 */
@Mod(WorkbenchSteps.MOD_ID)
public class WorkbenchSteps {
    public static final String MOD_ID = "workbenchsteps";

    public WorkbenchSteps() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
        MinecraftForge.EVENT_BUS.addListener(WorkbenchSteps::onScreenOpening);
    }

    private static boolean openOriginal;

    /** The next Truly Modular workbench screen opens as itself (for edit options only its own screen can draw). */
    public static void openOriginalOnce() {
        openOriginal = true;
    }

    private static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof CraftingScreen)) {
            return;
        }
        if (openOriginal) {
            openOriginal = false;
            return;
        }
        if (event.getNewScreen() instanceof CraftingScreen old && Config.useStepsScreen()) {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                event.setNewScreen(new StepsScreen(old.getMenu(), player.getInventory(), old.getTitle()));
            }
        }
    }
}
