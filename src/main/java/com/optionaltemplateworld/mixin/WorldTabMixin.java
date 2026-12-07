package com.optionaltemplateworld.mixin;

import com.optionaltemplateworld.OptionalTemplateWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Greys out the seed box, "Generate Structures" and "Bonus Chest" while "Template World" is the selected World Type. */
@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$WorldTab")
public abstract class WorldTabMixin {
    @Shadow
    @Final
    private EditBox seedEdit;

    private static final Component SEED_HINT =
            Component.translatable("selectWorld.seedInfo").withStyle(ChatFormatting.DARK_GRAY);
    private static final Component TEMPLATE_SEED_HINT =
            Component.translatable("optionaltemplateworld.seed_from_template").withStyle(ChatFormatting.DARK_GRAY);

    private static boolean optionaltemplateworld$isTemplate(WorldCreationUiState ui) {
        var preset = ui.getWorldType().preset();
        return preset != null && preset.is(OptionalTemplateWorld.TEMPLATE_PRESET);
    }

    @Unique
    private CreateWorldScreen optionaltemplateworld$screen;

    /** Both switches' active conditions get "and Template World is not selected" added. */
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/worldselection/SwitchGrid$SwitchBuilder;withIsActiveCondition(Ljava/util/function/BooleanSupplier;)Lnet/minecraft/client/gui/screens/worldselection/SwitchGrid$SwitchBuilder;"),
            require = 2, allow = 2)
    private BooleanSupplier optionaltemplateworld$disableSwitches(BooleanSupplier original) {
        // The screen is only known once the constructor finishes (see below); until then, behave as vanilla.
        return () -> original.getAsBoolean()
                && (optionaltemplateworld$screen == null || !optionaltemplateworld$isTemplate(optionaltemplateworld$screen.getUiState()));
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void optionaltemplateworld$disableSeed(CreateWorldScreen screen, CallbackInfo ci) {
        optionaltemplateworld$screen = screen;
        WorldCreationUiState ui = screen.getUiState();
        ui.addListener(this::optionaltemplateworld$updateSeed);
        optionaltemplateworld$updateSeed(ui);
    }

    private void optionaltemplateworld$updateSeed(WorldCreationUiState ui) {
        boolean enabled = !optionaltemplateworld$isTemplate(ui);
        seedEdit.setEditable(enabled);
        seedEdit.active = enabled;
        seedEdit.setHint(enabled ? SEED_HINT : TEMPLATE_SEED_HINT);
        if (!enabled) seedEdit.setFocused(false);
    }
}
