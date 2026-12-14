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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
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
    /** Blocks that keep a copy of their loot for each player (like Lootr's): looted by opening them for the player. */
    public static final TagKey<Block> THROUGH_MENU =
            TagKey.create(Registries.BLOCK, new ResourceLocation(MOD_ID, "loot_through_menu"));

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
            if (!throughMenu(state, be) && findHandler(be, event.getFace()) == null) return;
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

        if (throughMenu(state, be)) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            lootThroughMenu(sp, level, state, be, event.getHitVec());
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
            ItemStack rest = give(sp, inv, taken);
            if (rest.getCount() < taken.getCount()) moved = true;
            if (!rest.isEmpty()) {
                left = true;
                // Put what did not fit back where it came from.
                rest = handler.insertItem(slot, rest, false);
                if (!rest.isEmpty()) rest = ItemHandlerHelper.insertItem(handler, rest, false);
                if (!rest.isEmpty()) sp.drop(rest, false); // never delete items
            }
        }

        if (moved && (state.getBlock() instanceof ChestBlock || be instanceof RandomizableContainerBlockEntity)) {
            PiglinAi.angerNearbyPiglins(sp, true); // same as opening it
        }
        feedback(sp, level, be, state, moved, left);
    }

    private static void feedback(ServerPlayer sp, Level level, BlockEntity be, BlockState state, boolean moved, boolean left) {
        if (moved) {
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

    /**
     * Lootr (and blocks tagged quickloot:loot_through_menu) keep a separate copy of the loot for every player and
     * hide it from other mods.
     * Let Lootr open this player's copy as it normally would (loot rolling, decay, refresh,
     * advancements, stats), take the items out of the opened menu, and close it again.
     */
    private static void lootThroughMenu(ServerPlayer sp, Level level, BlockState state, BlockEntity be,
                                        net.minecraft.world.phys.BlockHitResult hit) {
        AbstractContainerMenu before = sp.containerMenu;
        boolean sneaking = sp.isShiftKeyDown();
        sp.setShiftKeyDown(false); // Lootr does something else when sneaking
        try {
            state.use(level, sp, InteractionHand.MAIN_HAND, hit);
        } finally {
            sp.setShiftKeyDown(sneaking);
        }
        AbstractContainerMenu menu = sp.containerMenu;
        if (menu == before || menu == sp.inventoryMenu) return; // did not open (blocked, decayed, ...)

        boolean moved = false;
        boolean left = false;
        IItemHandler inv = new PlayerMainInvWrapper(sp.getInventory());
        for (Slot slot : menu.slots) {
            if (slot.container == sp.getInventory() || !slot.hasItem() || !slot.mayPickup(sp)) continue;
            ItemStack inSlot = slot.getItem();
            ItemStack rest = give(sp, inv, inSlot.copy());
            if (rest.getCount() < inSlot.getCount()) {
                moved = true;
                slot.set(rest);
                slot.setChanged();
            }
            if (!rest.isEmpty()) left = true;
        }
        sp.closeContainer();
        if (isLootr(be)) refreshLootrLook(sp, be);
        feedback(sp, level, be, state, moved, left);
    }

    /**
     * Lootr draws a container as opened for the players in its openers list, but the client only redraws it when
     * Lootr's own model packet arrives. Opening and closing in one tick leaves the block state unchanged, so nothing
     * redraws it: send the block entity data (with this player in the openers list), then Lootr's model packet.
     */
    private static void refreshLootrLook(ServerPlayer sp, BlockEntity be) {
        net.minecraft.network.protocol.Packet<?> data = be.getUpdatePacket();
        if (data != null) sp.connection.send(data);
        try {
            Object msg = Class.forName("noobanidus.mods.lootr.network.UpdateModelData")
                    .getConstructor(BlockPos.class).newInstance(be.getBlockPos());
            Class.forName("noobanidus.mods.lootr.network.PacketHandler")
                    .getMethod("sendToInternal", Object.class, ServerPlayer.class).invoke(null, msg, sp);
        } catch (ReflectiveOperationException | LinkageError e) {
            BlockState state = be.getBlockState();
            be.getLevel().sendBlockUpdated(be.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Into the player's inventory. With Deep Pockets the inventory is its storage: adding goes through it, so loot
     * lands in storage (Temporary during an Endless Generation run), never on the hotbar.
     */
    private static ItemStack give(ServerPlayer sp, IItemHandler inv, ItemStack stack) {
        if (net.minecraftforge.fml.ModList.get().isLoaded("deeppockets")) {
            ItemStack s = stack.copy();
            sp.getInventory().add(s);
            return s;
        }
        return ItemHandlerHelper.insertItemStacked(inv, stack, false);
    }

    private static boolean throughMenu(BlockState state, BlockEntity be) {
        return isLootr(be) || state.is(THROUGH_MENU);
    }

    private static boolean isLootr(BlockEntity be) {
        return be.getClass().getName().startsWith("noobanidus.mods.lootr.");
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
