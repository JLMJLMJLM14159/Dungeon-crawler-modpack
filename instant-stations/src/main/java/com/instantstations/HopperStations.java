package com.instantstations;

import com.instantstations.core.Brew;
import com.instantstations.core.Cook;
import com.instantstations.core.Cook.Stack;
import com.instantstations.core.HopperCook;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The blocks' own slots, which hoppers (and droppers, hopper minecarts) fill: cooked or brewed at once, with the block's
 * hopper credit ({@link Credits#HOPPER}), never a player's.
 */
public final class HopperStations {
    private HopperStations() {}

    /** Writing the results back calls setItem again; that must not start another round. Server thread only. */
    private static boolean busy;

    /** Furnace slots: 0 input, 1 fuel, 2 output. */
    public static void furnace(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity be) {
        if (busy) return;
        StationKind kind = StationKind.of(state);
        if (kind == null || !kind.usesFuel()) return;
        busy = true;
        try {
            cookFurnace(level, pos, kind, be);
            Lit.update(level, pos);
        } finally {
            busy = false;
        }
    }

    private static void cookFurnace(Level level, BlockPos pos, StationKind kind, AbstractFurnaceBlockEntity be) {
        ItemStack input = be.getItem(0);
        if (input.isEmpty()) return;
        int credit = Credits.get(be, Credits.HOPPER);
        if (credit == 0 && be.getItem(1).isEmpty()) return;
        Map<ItemKey, Optional<AbstractCookingRecipe>> found = new HashMap<>();
        java.util.function.Function<ItemKey, Optional<AbstractCookingRecipe>> lookup = k -> found.computeIfAbsent(k,
                key -> level.getRecipeManager().getRecipeFor(kind.recipeType, new SimpleContainer(key.proto.copy()), level)
                        .map(r -> (AbstractCookingRecipe) r));
        HopperCook.Result<ItemKey> r = HopperCook.furnace(ItemKey.toStack(input), ItemKey.toStack(be.getItem(1)),
                ItemKey.toStack(be.getItem(2)), credit,
                k -> lookup.apply(k).map(c -> {
                    ItemStack res = c.getResultItem(level.registryAccess());
                    return res.isEmpty() ? null : new Cook.Recipe<>(ItemKey.of(res), res.getCount(), c.getCookingTime(), c.getExperience());
                }).orElse(null),
                k -> ForgeHooks.getBurnTime(k.proto, kind.recipeType) / kind.burnDivisor,
                k -> {
                    ItemStack rest = k.proto.getCraftingRemainingItem();
                    return rest.isEmpty() ? null : ItemKey.of(rest);
                },
                k -> k.proto.getMaxStackSize());
        if (r.cooked() == 0 && r.credit() == credit) return;
        AbstractCookingRecipe used = lookup.apply(ItemKey.of(input)).orElse(null);
        set(be, 0, ItemKey.toItem(r.input()));
        set(be, 1, ItemKey.toItem(r.fuel()));
        set(be, 2, ItemKey.toItem(r.output()));
        // XP waits in the block, as in vanilla, and pops out when it's broken.
        for (int i = 0; i < r.cooked() && used != null; i++) be.setRecipeUsed(used);
        for (Stack<ItemKey> s : r.spill()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, ItemKey.toItem(s));
        Credits.set(be, Credits.HOPPER, r.credit());
    }

    /** Brewing stand slots: 0-2 bottles, 3 ingredient, 4 blaze powder. */
    public static void brewing(Level level, BlockPos pos, BlockState state, BrewingStandBlockEntity be) {
        if (busy) return;
        busy = true;
        try {
            brew(level, pos, be);
            showBottles(level, pos, be);
        } finally {
            busy = false;
        }
    }

    private static void brew(Level level, BlockPos pos, BrewingStandBlockEntity be) {
        ItemStack ingredient = be.getItem(3).copy();
        if (ingredient.isEmpty()) return;
        int before = Credits.get(be, Credits.HOPPER);
        List<Stack<ItemKey>> bottles = new ArrayList<>();
        for (int i = 0; i < 3; i++) bottles.add(ItemKey.toStack(be.getItem(i)));
        Brew.Result<ItemKey> r = Brew.run(bottles, ItemKey.toStack(ingredient), ItemKey.toStack(be.getItem(4)), before,
                (bottle, ing) -> {
                    ItemStack out = BrewingRecipeRegistry.getOutput(bottle.proto, ing.proto);
                    return out.isEmpty() ? null : ItemKey.of(out);
                },
                ItemKey.of(new ItemStack(Items.BLAZE_POWDER)));
        int used = ingredient.getCount() - (r.ingredient() == null ? 0 : r.ingredient().count());
        if (used == 0 && r.brews() == before) return;
        for (int i = 0; i < 3; i++) {
            Stack<ItemKey> b = r.bottles().get(i);
            boolean changed = b != null && !b.equals(bottles.get(i));
            set(be, i, ItemKey.toItem(b));
            if (changed) Brewed.mark(be.getPersistentData(), i);
        }
        set(be, 3, ItemKey.toItem(r.ingredient()));
        set(be, 4, ItemKey.toItem(r.fuel()));
        ItemStack rest = ingredient.getCraftingRemainingItem();
        for (int i = 0; i < used && !rest.isEmpty(); i++)
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, rest.copy());
        Credits.set(be, Credits.HOPPER, r.brews());
        if (used > 0) level.levelEvent(1035, pos, 0);   // the brewing-finished sound
    }

    /** The bottles shown on the stand; vanilla's tick did this. */
    private static void showBottles(Level level, BlockPos pos, BrewingStandBlockEntity be) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BrewingStandBlock)) return;
        BlockState shown = state;
        for (int i = 0; i < BrewingStandBlock.HAS_BOTTLE.length; i++)
            shown = shown.setValue(BrewingStandBlock.HAS_BOTTLE[i], !be.getItem(i).isEmpty());
        if (shown != state) level.setBlock(pos, shown, 2);
    }

    private static void set(net.minecraft.world.Container c, int slot, ItemStack s) {
        if (!ItemStack.matches(c.getItem(slot), s)) c.setItem(slot, s);
    }
}
