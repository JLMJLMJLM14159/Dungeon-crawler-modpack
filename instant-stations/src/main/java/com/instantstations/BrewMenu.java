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
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;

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

    public BrewMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, buf.readBlockPos());
    }

    public BrewMenu(int id, Inventory inv, BlockPos pos) {
        super(Menus.BREW.get(), id);
        this.pos = pos;
        this.player = inv.player;
        int[][] bottles = {{56, 51}, {79, 58}, {102, 51}};
        for (int i = 0; i < 3; i++) addSlot(new Slot(items, i, bottles[i][0], bottles[i][1]) {
            @Override public boolean mayPlace(ItemStack s) { return BrewingRecipeRegistry.isValidInput(s); }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(items, INGREDIENT, 79, 17) {
            @Override public boolean mayPlace(ItemStack s) { return BrewingRecipeRegistry.isValidIngredient(s); }
        });
        addSlot(new Slot(items, FUEL, 17, 17) {
            @Override public boolean mayPlace(ItemStack s) { return s.is(Items.BLAZE_POWDER); }
        });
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
        for (int i = 0; i < 3; i++) set(i, ItemKey.toItem(r.bottles().get(i)));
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
}
