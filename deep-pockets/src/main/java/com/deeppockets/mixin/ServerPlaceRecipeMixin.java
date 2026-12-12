package com.deeppockets.mixin;

import com.deeppockets.Storage;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clicking a recipe in the recipe book: the ingredients are first taken out of storage into the hidden slots, where
 * the game looks for them. What isn't used goes back into storage at the end of the tick.
 */
@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeMixin {
    @Inject(method = "recipeClicked", at = @At("HEAD"))
    private void deeppockets$stage(ServerPlayer player, Recipe<?> recipe, boolean all, CallbackInfo ci) {
        if (recipe != null) Storage.stage(player, recipe.getIngredients(), all);
    }
}
