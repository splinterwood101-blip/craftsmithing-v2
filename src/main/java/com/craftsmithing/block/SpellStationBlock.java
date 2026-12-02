package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The spell station: drawn by its block entity renderer so its book can bob and open when you come close. */
public class SpellStationBlock extends StationBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public SpellStationBlock(Properties p) { super(Kind.SPELL, p); }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(SpellStationBlock::new); }

    @Override
    protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    /** nothing stored: it's only there to be drawn */
    public static class Entity extends BlockEntity {
        /** client: when the nearest player came close (game time), or -1 */
        public long openedAt = -1;

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.SPELL_STATION_BE.get(), pos, state); }
    }
}
