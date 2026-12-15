package com.instantstations;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.NetworkHooks;

/** Right-clicking a station opens this player's own menu instead of the block's shared one. */
public final class Clicks {
    private Clicks() {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        Level level = e.getLevel();
        BlockPos pos = e.getPos();
        BlockState state = level.getBlockState(pos);
        StationKind kind = StationKind.of(state);
        if (kind == null || p.isSpectator() || !takesOver(kind, state, p)) return;
        if (p.isSecondaryUseActive() && (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (p instanceof ServerPlayer sp) open(sp, kind, pos);
    }

    static boolean takesOver(StationKind kind, BlockState state, Player p) {
        if (kind != StationKind.CAMPFIRE) return true;
        // Only a lit campfire; lighting or putting it out stays vanilla.
        return state.getValue(CampfireBlock.LIT) && !lightsOrDouses(p.getMainHandItem()) && !lightsOrDouses(p.getOffhandItem());
    }

    static boolean lightsOrDouses(ItemStack s) {
        return s.getItem() instanceof FlintAndSteelItem || s.getItem() instanceof FireChargeItem
                || s.getItem() instanceof ShovelItem || s.is(Items.WATER_BUCKET) || s.getItem() instanceof PotionItem;
    }

    static void open(ServerPlayer p, StationKind kind, BlockPos pos) {
        giveOldItems(p, p.level().getBlockEntity(pos));
        Component title = Component.translatable(kind.title);
        if (kind == StationKind.BREWING) {
            NetworkHooks.openScreen(p, new SimpleMenuProvider((id, inv, pl) -> new BrewMenu(id, inv, pos), title),
                    buf -> buf.writeBlockPos(pos));
        } else {
            NetworkHooks.openScreen(p, new SimpleMenuProvider((id, inv, pl) -> new CookMenu(id, inv, kind, pos), title),
                    buf -> buf.writeEnum(kind).writeBlockPos(pos));
        }
    }

    /**
     * The block's own slots belong to hoppers now. The player who opens it gets what is finished there: a furnace's
     * output (and the XP for it, as when taking it in vanilla), or a brewing stand's bottles once no ingredient is left.
     * A campfire's slots (from before this mod) are all handed over.
     */
    static void giveOldItems(ServerPlayer p, BlockEntity be) {
        if (be instanceof CampfireBlockEntity camp) {
            boolean any = false;
            for (int i = 0; i < camp.getItems().size(); i++) {
                ItemStack s = camp.getItems().set(i, ItemStack.EMPTY);
                if (!s.isEmpty()) { p.getInventory().placeItemBackInInventory(s); any = true; }
            }
            if (any) {
                camp.setChanged();
                p.level().sendBlockUpdated(camp.getBlockPos(), camp.getBlockState(), camp.getBlockState(), 3);
            }
            return;
        }
        if (be instanceof AbstractFurnaceBlockEntity furnace) {
            hand(p, furnace, 2);
            furnace.awardUsedRecipesAndPopExperience(p);
        } else if (be instanceof BrewingStandBlockEntity stand && stand.getItem(3).isEmpty()) {
            for (int i = 0; i < 3; i++) hand(p, stand, i);
        }
    }

    private static void hand(ServerPlayer p, Container c, int slot) {
        ItemStack s = c.removeItemNoUpdate(slot);
        if (s.isEmpty()) return;
        p.getInventory().placeItemBackInInventory(s);
        c.setChanged();
    }
}
