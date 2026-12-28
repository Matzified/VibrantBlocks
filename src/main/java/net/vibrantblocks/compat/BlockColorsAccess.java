package net.vibrantblocks.compat;

import net.minecraft.world.level.block.Block;

/**
 * Exposes tint registration lookup on {@code BlockColors}.
 */
public interface BlockColorsAccess {
    boolean vibrantblocks$hasTint(Block block);
}
