package com.instantstations;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A furnace looks lit while anyone has fuel credit left in it. */
final class Lit {
    private Lit() {}

    static void update(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        StationKind kind = StationKind.of(state);
        BlockEntity be = level.getBlockEntity(pos);
        if (kind == null || !kind.usesFuel() || be == null || !state.hasProperty(BlockStateProperties.LIT)) return;
        boolean lit = Credits.any(be);
        if (state.getValue(BlockStateProperties.LIT) != lit)
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), 3);
    }
}
