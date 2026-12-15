package com.instantstations;

import com.instantstations.core.Brew;
import com.instantstations.core.Cook.Stack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.ArrayList;
import java.util.List;

/** One player's own brewing stand: 3 bottles, an ingredient and blaze powder; brews at once. */
public class BrewMenu extends AbstractContainerMenu {
    public static final int INGREDIENT = 3, FUEL = 4, SIZE = 5, INV = 5;

    public final BlockPos pos;
    private final Player player;
    private final SimpleContainer items = new SimpleContainer(SIZE);
    private final DataSlot brews = DataSlot.standalone();
    private boolean working;
    /** The potion each bottle slot's bottle was brewed into here (null: not brewed here), for the brewing triggers. */
    private final Potion[] brewed = new Potion[3];

    public BrewMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, buf.readBlockPos());
    }

    public BrewMenu(int id, Inventory inv, BlockPos pos) {
        super(Menus.BREW.get(), id);
        this.pos = pos;
        this.player = inv.player;
        int[][] bottles = {{56, 51}, {79, 58}, {102, 51}};
        for (int i = 0; i < 3; i++) addSlot(new BottleSlot(i, bottles[i][0], bottles[i][1]));
        addSlot(new FilterSlot(items, INGREDIENT, 79, 17, BrewingRecipeRegistry::isValidIngredient, 64));
        addSlot(new FilterSlot(items, FUEL, 17, 17, s -> s.is(Items.BLAZE_POWDER), 64));
        for (int j = 0; j < 3; j++)
            for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i + j * 9 + 9, 8 + i * 18, 84 + j * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + i * 18, 142));
        addDataSlot(brews);
        items.addListener(this::slotsChanged);
        if (!player.level().isClientSide) updateBrews();
    }

    /** Brews left from this player's blaze powder in this stand. */
    public int brews() { return brews.get(); }

    @Override
    public void slotsChanged(Container c) {
        super.slotsChanged(c);
        if (player.level().isClientSide || working) return;
        working = true;
        try { brew(); } finally { working = false; }
    }

    private void brew() {
        BlockEntity be = player.level().getBlockEntity(pos);
        if (be == null) return;
        List<Stack<ItemKey>> bottles = new ArrayList<>();
        for (int i = 0; i < 3; i++) bottles.add(ItemKey.toStack(items.getItem(i)));
        ItemStack ingredientBefore = items.getItem(INGREDIENT).copy();
        int before = Credits.get(be, player.getUUID());
        Brew.Result<ItemKey> r = Brew.run(bottles, ItemKey.toStack(ingredientBefore),
                ItemKey.toStack(items.getItem(FUEL)), before,
                (bottle, ing) -> {
                    ItemStack out = BrewingRecipeRegistry.getOutput(bottle.proto, ing.proto);
                    return out.isEmpty() ? null : ItemKey.of(out);
                },
                ItemKey.of(new ItemStack(Items.BLAZE_POWDER)));
        for (int i = 0; i < 3; i++) {
            Stack<ItemKey> b = r.bottles().get(i);
            if (b != null && !b.equals(bottles.get(i))) brewed[i] = PotionUtils.getPotion(b.item().proto);
            set(i, ItemKey.toItem(b));
        }
        set(INGREDIENT, ItemKey.toItem(r.ingredient()));
        set(FUEL, ItemKey.toItem(r.fuel()));
        int used = ingredientBefore.getCount() - (r.ingredient() == null ? 0 : r.ingredient().count());
        ItemStack rest = ingredientBefore.getCraftingRemainingItem();
        for (int i = 0; i < used && !rest.isEmpty(); i++) player.getInventory().placeItemBackInInventory(rest.copy());
        if (r.brews() != before) Credits.set(be, player.getUUID(), r.brews());
        updateBrews();
    }

    private void set(int slot, ItemStack s) {
        if (!ItemStack.matches(items.getItem(slot), s)) items.setItem(slot, s);
    }

    private void updateBrews() {
        BlockEntity be = player.level().getBlockEntity(pos);
        brews.set(be == null ? 0 : Credits.get(be, player.getUUID()));
    }

    @Override
    public boolean stillValid(Player p) {
        return StationKind.of(p.level().getBlockState(pos)) == StationKind.BREWING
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
        if (index >= INV) {
            boolean moved = false;
            if (s.is(Items.BLAZE_POWDER)) moved = moveItemStackTo(s, FUEL, FUEL + 1, false);
            if (!moved && BrewingRecipeRegistry.isValidIngredient(s)) moved = moveItemStackTo(s, INGREDIENT, INGREDIENT + 1, false);
            if (!moved && BrewingRecipeRegistry.isValidInput(s) && s.getCount() == 1) moved = moveItemStackTo(s, 0, 3, false);
            if (!moved) {
                int hotbar = INV + 27;
                moved = index < hotbar ? moveItemStackTo(s, hotbar, hotbar + 9, false)
                        : moveItemStackTo(s, INV, hotbar, false);
            }
            if (!moved) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(s, INV, INV + 36, true)) return ItemStack.EMPTY;
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (s.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, s);
        return copy;
    }

    /** A bottle slot. Taking out a bottle brewed here fires the brewing triggers, like vanilla's ("Local Brewery"). */
    private class BottleSlot extends FilterSlot {
        private final int i;

        BottleSlot(int i, int x, int y) {
            super(items, i, x, y, BrewingRecipeRegistry::isValidInput, 1);
            this.i = i;
        }

        @Override public void setByPlayer(ItemStack s) {
            // A bottle the player put in hasn't been brewed yet. (Picking one up also lands here, with an empty
            // stack, just before onTake: that must keep the flag.)
            if (!s.isEmpty()) brewed[i] = null;
            super.setByPlayer(s);
        }

        @Override public void onTake(Player p, ItemStack s) {
            Potion potion = brewed[i];
            brewed[i] = null;
            if (potion != null && p instanceof ServerPlayer sp) {
                ForgeEventFactory.onPlayerBrewedPotion(sp, s);
                CriteriaTriggers.BREWED_POTION.trigger(sp, potion);
            }
            super.onTake(p, s);
        }
    }
}
