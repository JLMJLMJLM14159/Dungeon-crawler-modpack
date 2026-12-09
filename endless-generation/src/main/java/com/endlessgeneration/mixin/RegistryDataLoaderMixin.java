package com.endlessgeneration.mixin;

import com.endlessgeneration.EndlessGeneration;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Holder;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Minecraft treats data-file entries that don't come from vanilla as "experimental", which makes the
 * "experimental settings" warning appear. Register this mod's own entries (the dungeon dimension and its
 * dimension type) and all processor lists (they only change how rooms look) as stable instead.
 */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {
    @Redirect(method = "loadRegistryContents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/WritableRegistry;register(Lnet/minecraft/resources/ResourceKey;Ljava/lang/Object;Lcom/mojang/serialization/Lifecycle;)Lnet/minecraft/core/Holder$Reference;"))
    private static <E> Holder.Reference<E> endlessgeneration$stable(WritableRegistry<E> registry, ResourceKey<E> key, E value, Lifecycle lifecycle) {
        boolean ours = key.location().getNamespace().equals(EndlessGeneration.MOD_ID) || key.registry().equals(Registries.PROCESSOR_LIST.location());
        return registry.register(key, value, ours ? Lifecycle.stable() : lifecycle);
    }
}
