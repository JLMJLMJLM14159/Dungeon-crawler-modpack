package com.quickloot;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Shift + right-click a container block to move its contents into your inventory.
 */
@Mod(QuickLoot.MOD_ID)
public final class QuickLoot {
    public static final String MOD_ID = "quickloot";

    /** Blocks that Quick Loot leaves alone (shift + right-click works as normal on them). */
    public static final TagKey<Block> IGNORED =
            TagKey.create(Registries.BLOCK, new ResourceLocation(MOD_ID, "ignored"));

    private static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue EMPTY_HAND_ONLY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        EMPTY_HAND_ONLY = b
                .comment("Only take items when your main hand is empty.",
                        "Turn this on if you place blocks against chests while sneaking (hoppers, for example).")
                .define("emptyHandOnly", false);
        SPEC = b.build();
    }

    public QuickLoot() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator()) return;
        if (SPEC.isLoaded() && EMPTY_HAND_ONLY.get() && !player.getMainHandItem().isEmpty()) return;

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (state.is(IGNORED)) return;
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return;

        // Runs on both sides so the client does not open the chest or place a block;
        // the actual moving of items only happens on the server.
        if (!(player instanceof ServerPlayer sp)) {
            if (findHandler(be, event.getFace()) == null) return;
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }

        if (be instanceof BaseContainerBlockEntity base && !base.canOpen(sp)) {
            // Locked container (/data ... Lock): vanilla shows its own "is locked" message.
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }

        // Generate loot in unopened loot chests with this player as the opener (luck, advancements).
        unpack(be, sp);
        if (state.getBlock() instanceof ChestBlock && state.hasProperty(ChestBlock.TYPE)
                && state.getValue(ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE) {
            unpack(level.getBlockEntity(pos.relative(ChestBlock.getConnectedDirection(state))), sp);
        }

        IItemHandler handler = findHandler(be, event.getFace());
        if (handler == null) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);

        boolean moved = false;
        boolean left = false;
        IItemHandler inv = new PlayerMainInvWrapper(sp.getInventory());
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack inSlot = handler.getStackInSlot(slot);
            if (inSlot.isEmpty()) continue;
            ItemStack taken = handler.extractItem(slot, inSlot.getCount(), false);
            if (taken.isEmpty()) continue; // slot does not allow taking (e.g. some machine inputs)
            ItemStack rest = ItemHandlerHelper.insertItemStacked(inv, taken, false);
            if (rest.getCount() < taken.getCount()) moved = true;
            if (!rest.isEmpty()) {
                left = true;
                // Put what did not fit back where it came from.
                rest = handler.insertItem(slot, rest, false);
                if (!rest.isEmpty()) rest = ItemHandlerHelper.insertItem(handler, rest, false);
                if (!rest.isEmpty()) sp.drop(rest, false); // never delete items
            }
        }

        if (moved) {
            if (state.getBlock() instanceof ChestBlock || be instanceof RandomizableContainerBlockEntity) {
                PiglinAi.angerNearbyPiglins(sp, true); // same as opening it
            }
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
                    0.3f, ((sp.getRandom().nextFloat() - sp.getRandom().nextFloat()) * 0.7f + 1f) * 2f);
            be.setChanged();
            sp.containerMenu.broadcastChanges();
            sp.inventoryMenu.broadcastChanges();
        }
        if (left) {
            sp.displayClientMessage(Component.translatableWithFallback("quickloot.not_enough_space",
                    "Not enough space: there is still loot inside the %s", name(be, state))
                    .withStyle(ChatFormatting.YELLOW), true);
        }
    }

    @Nullable
    private static IItemHandler findHandler(BlockEntity be, @Nullable Direction face) {
        IItemHandler h = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        if (h != null && h.getSlots() > 0) return h;
        // Furnaces and similar only expose per-side handlers; use the whole inventory instead.
        if (be instanceof Container c && c.getContainerSize() > 0) return new InvWrapper(c);
        if (face != null) {
            h = be.getCapability(ForgeCapabilities.ITEM_HANDLER, face).orElse(null);
            if (h != null && h.getSlots() > 0) return h;
        }
        return null;
    }

    private static void unpack(@Nullable BlockEntity be, Player player) {
        if (be instanceof RandomizableContainerBlockEntity r) r.unpackLootTable(player);
    }

    private static Component name(BlockEntity be, BlockState state) {
        if (be instanceof Nameable n && n.hasCustomName()) return n.getDisplayName();
        // "chest", not "Chest", in the middle of a sentence. Player-given names are kept as typed.
        return Component.literal(state.getBlock().getName().getString().toLowerCase(Locale.ROOT));
    }
}
