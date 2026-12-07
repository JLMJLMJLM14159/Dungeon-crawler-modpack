package com.endlessgeneration.mixin;

import com.endlessgeneration.EndlessGeneration;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla counts any world with more than the 3 vanilla dimensions as "experimental", which shows the
 * "experimental settings" warning. Don't count the dungeon dimension.
 */
@Mixin(WorldDimensions.class)
public abstract class WorldDimensionsMixin {
    @Unique
    private static final ResourceKey<LevelStem> endlessgeneration$DUNGEON_STEM =
            ResourceKey.create(Registries.LEVEL_STEM, EndlessGeneration.DUNGEON.location());
    @Unique
    private static final ThreadLocal<Boolean> endlessgeneration$hasDungeon = ThreadLocal.withInitial(() -> false);

    /** The dungeon dimension itself counts as stable. */
    @Inject(method = "checkStability", at = @At("HEAD"), cancellable = true)
    private static void endlessgeneration$stableDungeon(ResourceKey<LevelStem> key, LevelStem stem, CallbackInfoReturnable<Lifecycle> cir) {
        if (key.equals(endlessgeneration$DUNGEON_STEM)) cir.setReturnValue(Lifecycle.stable());
    }

    @Inject(method = "bake", at = @At("HEAD"))
    private void endlessgeneration$noteDungeon(Registry<LevelStem> stemRegistry, CallbackInfoReturnable<?> cir) {
        endlessgeneration$hasDungeon.set(stemRegistry.containsKey(endlessgeneration$DUNGEON_STEM)
                || ((WorldDimensions) (Object) this).dimensions().containsKey(endlessgeneration$DUNGEON_STEM));
    }

    /** "Are there exactly 3 dimensions?" becomes "3, plus the dungeon if it's there". */
    @Redirect(method = "bake", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
            target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;VANILLA_DIMENSION_COUNT:I"))
    private int endlessgeneration$countDungeon() {
        return 3 + (endlessgeneration$hasDungeon.get() ? 1 : 0);
    }
}
