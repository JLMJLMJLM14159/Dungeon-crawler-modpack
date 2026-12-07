package com.optionaltemplateworld;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(OptionalTemplateWorld.MOD_ID)
public class OptionalTemplateWorld {
    public static final String MOD_ID = "optionaltemplateworld";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** The world preset ("World Type") added by this mod. Defined in data/optionaltemplateworld/worldgen/world_preset/template.json. */
    public static final ResourceKey<WorldPreset> TEMPLATE_PRESET =
            ResourceKey.create(Registries.WORLD_PRESET, new ResourceLocation(MOD_ID, "template"));

    public OptionalTemplateWorld() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
    }
}
