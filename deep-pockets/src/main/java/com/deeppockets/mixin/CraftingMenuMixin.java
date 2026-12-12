package com.deeppockets.mixin;

import com.deeppockets.Marks;
import com.deeppockets.Runs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In a run, crafting with anything temporary makes something temporary (both crafting grids use this). */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {
    @Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
    private static void deeppockets$markResult(AbstractContainerMenu menu, Level level, Player player, CraftingContainer grid,
                                               ResultContainer result, CallbackInfo ci) {
        if (level.isClientSide() || !(player instanceof ServerPlayer p) || !Runs.inRun(p)) return;
        ItemStack out = result.getItem(0);
        if (out.isEmpty() || Marks.isMarked(out)) return;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            if (Marks.isMarked(grid.getItem(i))) {
                Marks.mark(out);   // the client gets the change with the menu's next update
                return;
            }
        }
    }
}
