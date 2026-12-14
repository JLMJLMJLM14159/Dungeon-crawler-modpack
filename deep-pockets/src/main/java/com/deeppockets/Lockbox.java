package com.deeppockets;

import net.minecraft.world.level.block.Block;

/**
 * No longer does anything (since 1.7.0 every block mined in a run drops Safe items; for Safe loot in a chest, use the
 * safe chest). Kept so rooms and worlds with lockboxes in them still load. It can't be broken.
 */
public final class Lockbox extends Block {
    public Lockbox(Properties props) { super(props); }
}
