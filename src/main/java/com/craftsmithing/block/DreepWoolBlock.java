package com.craftsmithing.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Dreep Wool: looks like ordinary wool, but landing on it never hurts. */
public class DreepWoolBlock extends Block {
    public DreepWoolBlock(Properties p) { super(p); }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.resetFallDistance(); // no fall damage at all
    }
}
