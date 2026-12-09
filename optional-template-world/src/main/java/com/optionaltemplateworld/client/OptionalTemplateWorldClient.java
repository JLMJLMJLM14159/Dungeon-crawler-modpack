package com.optionaltemplateworld.client;

import com.optionaltemplateworld.Config;
import com.optionaltemplateworld.OptionalTemplateWorld;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterPresetEditorsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class OptionalTemplateWorldClient {
    /** Create-world screens we've already switched to our world type (init runs again on resize / returning from sub-screens). */
    private static final Set<Screen> DEFAULTED = Collections.newSetFromMap(new WeakHashMap<>());

    private OptionalTemplateWorldClient() {}

    @Mod.EventBusSubscriber(modid = OptionalTemplateWorld.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void registerPresetEditors(RegisterPresetEditorsEvent event) {
            // Enables the "Customize" button when "Template World" is the selected World Type.
            event.register(OptionalTemplateWorld.TEMPLATE_PRESET, (parent, context) -> new TemplateSelectScreen(parent));
        }
    }

    @Mod.EventBusSubscriber(modid = OptionalTemplateWorld.MOD_ID, value = Dist.CLIENT)
    public static final class GameEvents {
        @SubscribeEvent
        public static void onScreenInit(ScreenEvent.Init.Post event) {
            if (!(event.getScreen() instanceof CreateWorldScreen screen)) return;
            if (!Config.DEFAULT_WORLD_TYPE.get() || !DEFAULTED.add(screen)) return;

            WorldCreationUiState ui = screen.getUiState();
            for (WorldCreationUiState.WorldTypeEntry entry : ui.getNormalPresetList()) {
                if (entry.preset() != null && entry.preset().is(OptionalTemplateWorld.TEMPLATE_PRESET)) {
                    ui.setWorldType(entry);
                    return;
                }
            }
        }
    }
}
