package com.instantstations;

import com.instantstations.core.Cook;
import com.instantstations.core.Cook.Stack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** One player's own furnace, blast furnace, smoker or campfire: 9 in, (1 fuel,) 9 out; cooks everything at once. */
public class CookMenu extends AbstractContainerMenu {
    public static final int FUEL = 9, OUT = 10, SIZE = 19;

    public final StationKind kind;
    public final BlockPos pos;
    private final Player player;
    private final SimpleContainer items = new SimpleContainer(SIZE);
    private final DataSlot fire = DataSlot.standalone();
    private final int outStart, invStart;
    private boolean working;

    /** Client side, from the open packet. */
    public CookMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, buf.readEnum(StationKind.class), buf.readBlockPos());
    }

    public CookMenu(int id, Inventory inv, StationKind kind, BlockPos pos) {
        super(Menus.COOK.get(), id);
        this.kind = kind;
        this.pos = pos;
        this.player = inv.player;
        for (int j = 0; j < 3; j++)
            for (int i = 0; i < 3; i++) addSlot(new FilterSlot(items, i + j * 3, 8 + i * 18, 17 + j * 18, s -> true, 64));
        if (kind.usesFuel()) addSlot(new FilterSlot(items, FUEL, 71, 53, s -> burnTicks(s) > 0, 64));
        outStart = slots.size();
        for (int j = 0; j < 3; j++)
            for (int i = 0; i < 3; i++) addSlot(new OutputSlot(OUT + i + j * 3, 116 + i * 18, 17 + j * 18));
        invStart = slots.size();
        for (int j = 0; j < 3; j++)
            for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i + j * 9 + 9, 8 + i * 18, 84 + j * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + i * 18, 142));
        addDataSlot(fire);
        items.addListener(this::slotsChanged);
        if (!player.level().isClientSide) updateFire();
    }

    /** The fire number: how many more items this player's leftover fuel covers here. */
    public int fire() { return fire.get(); }

    int burnTicks(ItemStack s) {
        if (!kind.usesFuel()) return 0;
        return ForgeHooks.getBurnTime(s, kind.recipeType) / kind.burnDivisor;
    }

    @Override
    public void slotsChanged(Container c) {
        super.slotsChanged(c);
        if (player.level().isClientSide || working) return;
        working = true;
        try { cook(); } finally { working = false; }
    }

    private void cook() {
        Level level = player.level();
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return;
        List<Stack<ItemKey>> in = new ArrayList<>(), out = new ArrayList<>();
        for (int i = 0; i < 9; i++) in.add(ItemKey.toStack(items.getItem(i)));
        for (int i = 0; i < 9; i++) out.add(ItemKey.toStack(items.getItem(OUT + i)));
        Stack<ItemKey> fuel = ItemKey.toStack(items.getItem(FUEL));
        int credit = kind.usesFuel() ? Credits.get(be, player.getUUID()) : 0;
        Map<ItemKey, Optional<Cook.Recipe<ItemKey>>> recipes = new HashMap<>();
        Cook.Result<ItemKey> r = Cook.run(in, fuel, credit, out,
                k -> recipes.computeIfAbsent(k, this::recipe).orElse(null),
                kind.usesFuel() ? k -> burnTicks(k.proto) : null,
                k -> {
                    ItemStack rest = k.proto.getCraftingRemainingItem();
                    return rest.isEmpty() ? null : ItemKey.of(rest);
                },
                k -> k.proto.getMaxStackSize());
        for (int i = 0; i < 9; i++) set(i, ItemKey.toItem(r.inputs().get(i)));
        for (int i = 0; i < 9; i++) set(OUT + i, ItemKey.toItem(r.outputs().get(i)));
        set(FUEL, ItemKey.toItem(r.fuel()));
        for (Stack<ItemKey> left : r.fuelLeftovers()) {
            ItemStack s = ItemKey.toItem(left);
            if (items.getItem(FUEL).isEmpty()) items.setItem(FUEL, s);
            else player.getInventory().placeItemBackInInventory(s);
        }
        if (kind.usesFuel() && r.credit() != credit) {
            Credits.set(be, player.getUUID(), r.credit());
            Lit.update(level, pos);
        }
        if (r.xp() > 0 && level instanceof ServerLevel sl) {
            int whole = Mth.floor(r.xp());
            float part = Mth.frac(r.xp());
            if (part > 0 && Math.random() < part) whole++;
            ExperienceOrb.award(sl, player.position(), whole);
        }
        updateFire();
    }

    private void set(int slot, ItemStack s) {
        if (!ItemStack.matches(items.getItem(slot), s)) items.setItem(slot, s);
    }

    private Optional<Cook.Recipe<ItemKey>> recipe(ItemKey k) {
        Level level = player.level();
        return level.getRecipeManager()
                .getRecipeFor(kind.recipeType, new SimpleContainer(k.proto.copy()), level)
                .map(rec -> {
                    AbstractCookingRecipe c = (AbstractCookingRecipe) rec;
                    ItemStack res = c.getResultItem(level.registryAccess());
                    if (res.isEmpty()) return null;
                    int ticks = kind.usesFuel() ? c.getCookingTime() : 0;
                    return new Cook.Recipe<>(ItemKey.of(res), res.getCount(), ticks, c.getExperience());
                });
    }

    private void updateFire() {
        BlockEntity be = player.level().getBlockEntity(pos);
        fire.set(be == null || !kind.usesFuel() ? 0 : Credits.get(be, player.getUUID()) / kind.standardTicks);
    }

    @Override
    public boolean stillValid(Player p) {
        return StationKind.of(p.level().getBlockState(pos)) == kind
                && p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide) clearContainer(p, items);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem();
        ItemStack copy = s.copy();
        if (index >= invStart) {
            boolean moved = false;
            if (recipe(ItemKey.of(s)).isPresent()) {
                // Like vanilla: something cookable never falls through to the fuel slot (it'd be burned).
                if (!moveItemStackTo(s, 0, 9, false)) return ItemStack.EMPTY;
                moved = true;
            } else if (kind.usesFuel() && burnTicks(s) > 0) moved = moveItemStackTo(s, 9, 10, false);
            if (!moved) {
                int hotbar = invStart + 27;
                moved = index < hotbar ? moveItemStackTo(s, hotbar, hotbar + 9, false)
                        : moveItemStackTo(s, invStart, hotbar, false);
            }
            if (!moved) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(s, invStart, invStart + 36, true)) return ItemStack.EMPTY;
            if (index >= outStart) slot.onQuickCraft(s, copy);
        }
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (s.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, s);
        return copy;
    }

    /** Take-only; fires the "smelted" triggers like the furnace's result slot. */
    private class OutputSlot extends Slot {
        private int removed;

        OutputSlot(int index, int x, int y) { super(items, index, x, y); }

        @Override public boolean mayPlace(ItemStack s) { return false; }

        @Override public ItemStack remove(int n) {
            if (hasItem()) removed += Math.min(n, getItem().getCount());
            return super.remove(n);
        }

        @Override public void onTake(Player p, ItemStack s) {
            checkTakeAchievements(s);
            super.onTake(p, s);
        }

        /** A number key taking the output onto the hotbar counts like any other take. */
        @Override protected void onSwapCraft(int n) {
            removed += n;
        }

        @Override protected void onQuickCraft(ItemStack s, int n) {
            removed += n;
            checkTakeAchievements(s);
        }

        @Override protected void checkTakeAchievements(ItemStack s) {
            s.onCraftedBy(player.level(), player, removed);
            if (player instanceof ServerPlayer && removed > 0) ForgeEventFactory.firePlayerSmeltedEvent(player, s);
            removed = 0;
        }
    }
}
