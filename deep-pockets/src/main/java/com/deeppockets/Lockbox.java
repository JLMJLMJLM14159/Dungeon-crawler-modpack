package com.deeppockets;

import com.deeppockets.core.Touching;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.ArrayList;
import java.util.List;

/**
 * Placed by dungeon builders next to blocks that should drop Safe items when mined during a run. It does nothing else
 * and can't be broken. (For Safe loot in a chest, use the safe chest.)
 */
public final class Lockbox extends Block {
    public Lockbox(Properties props) { super(props); }

    /** Whether a lockbox touches the block at {@code pos} (for a double chest: either half). */
    public static boolean touches(Level level, BlockPos pos) {
        List<Touching.Pos> blocks = new ArrayList<>(List.of(of(pos)));
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE)
            blocks.add(of(pos.relative(ChestBlock.getConnectedDirection(state))));
        return Touching.any(blocks, p -> level.getBlockState(new BlockPos(p.x(), p.y(), p.z())).is(DeepPockets.LOCKBOX.get()));
    }

    private static Touching.Pos of(BlockPos p) { return new Touching.Pos(p.getX(), p.getY(), p.getZ()); }
}
