package com.instantstations;

import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The blocks this mod takes over, with each one's recipe type and fuel rules. */
public enum StationKind {
    FURNACE(RecipeType.SMELTING, 200, 1, "container.furnace"),
    BLAST(RecipeType.BLASTING, 100, 2, "container.blast_furnace"),
    SMOKER(RecipeType.SMOKING, 100, 2, "container.smoker"),
    CAMPFIRE(RecipeType.CAMPFIRE_COOKING, 0, 0, "block.minecraft.campfire"),
    BREWING(null, 0, 0, "container.brewing");

    public final RecipeType<? extends AbstractCookingRecipe> recipeType;
    /** Ticks per item at this block's standard speed: the fire number is credit / this. */
    public final int standardTicks;
    /** Vanilla halves fuel in the blast furnace and smoker. */
    public final int burnDivisor;
    public final String title;

    StationKind(RecipeType<? extends AbstractCookingRecipe> recipeType, int standardTicks, int burnDivisor, String title) {
        this.recipeType = recipeType;
        this.standardTicks = standardTicks;
        this.burnDivisor = burnDivisor;
        this.title = title;
    }

    public boolean usesFuel() { return burnDivisor > 0; }

    /** The kind of station this block is, or null. */
    public static StationKind of(BlockState state) {
        var b = state.getBlock();
        if (b instanceof FurnaceBlock) return FURNACE;
        if (b instanceof BlastFurnaceBlock) return BLAST;
        if (b instanceof SmokerBlock) return SMOKER;
        if (b instanceof CampfireBlock) return CAMPFIRE;
        if (b instanceof BrewingStandBlock) return BREWING;
        return null;
    }
}
