package com.optionaltemplateworld.mixin;

import com.mojang.serialization.Lifecycle;
import com.optionaltemplateworld.Config;
import com.optionaltemplateworld.TemplateManager;
import com.optionaltemplateworld.OptionalTemplateWorld;
import com.optionaltemplateworld.client.CopyProgressScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
    @Shadow
    protected abstract void removeTempDataPackDir();

    /**
     * Runs after the player pressed "Create New World" (and accepted any experimental-settings warning).
     * If our world type is selected, unzip the template into the new save folder and open it instead of generating.
     */
    @Inject(method = "createNewWorld", at = @At("HEAD"), cancellable = true)
    private void optionaltemplateworld$createFromTemplate(PrimaryLevelData.SpecialWorldProperty specialWorldProperty,
                                                   LayeredRegistryAccess<RegistryLayer> registries,
                                                   Lifecycle lifecycle, CallbackInfo ci) {
        CreateWorldScreen self = (CreateWorldScreen) (Object) this;
        WorldCreationUiState ui = self.getUiState();
        var preset = ui.getWorldType().preset();
        if (preset == null || !preset.is(OptionalTemplateWorld.TEMPLATE_PRESET)) return;

        ci.cancel();
        Minecraft mc = Minecraft.getInstance();
        Path folder = TemplateManager.templateFolder();
        String template = TemplateManager.getEffectiveSelection();
        if (template == null) {
            showError(mc, self, Component.translatable("optionaltemplateworld.error.no_templates", folder.toString()));
            return;
        }

        String targetFolder = ui.getTargetFolder();
        Path worldDir = mc.getLevelSource().getBaseDir().resolve(targetFolder);
        String levelName = ui.getName().trim();
        TemplateManager.ScreenSettings settings = Config.APPLY_SCREEN_SETTINGS.get()
                ? new TemplateManager.ScreenSettings(ui.getGameMode().gameType, ui.isHardcore(), ui.getDifficulty(), ui.isAllowCheats())
                : null;

        // Unzip on a background thread so the game keeps responding; the progress screen shows how far along it is.
        TemplateManager.Progress progress = new TemplateManager.Progress();
        mc.forceSetScreen(new CopyProgressScreen(TemplateManager.displayName(template), progress));
        Thread worker = new Thread(() -> {
            try {
                TemplateManager.createWorldFromTemplate(template, worldDir, levelName, settings, progress);
            } catch (TemplateManager.CancelledException e) {
                OptionalTemplateWorld.LOGGER.info("Cancelled copying template {}", template);
                mc.execute(() -> mc.setScreen(self));
                return;
            } catch (Exception e) {
                OptionalTemplateWorld.LOGGER.error("Failed to create world from template {}", template, e);
                mc.execute(() -> showError(mc, self, Component.translatable("optionaltemplateworld.error.failed",
                        TemplateManager.displayName(template), String.valueOf(e.getMessage()))));
                return;
            }
            mc.execute(() -> {
                OptionalTemplateWorld.LOGGER.info("Created world '{}' from template {}", targetFolder, template);
                removeTempDataPackDir();
                mc.createWorldOpenFlows().loadLevel(new SelectWorldScreen(new TitleScreen()), targetFolder);
            });
        }, "Optional Template World copy");
        worker.setDaemon(true);
        worker.start();
    }

    private static void showError(Minecraft mc, CreateWorldScreen screen, Component message) {
        mc.setScreen(new AlertScreen(() -> mc.setScreen(screen), Component.translatable("optionaltemplateworld.error.title"), message));
    }
}
