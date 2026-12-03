package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A class banner (warrior, ranger, psyco, summoner, builder, scavenger), standing on its pole or hung on a wall.
 * Drawn by its block entity renderer so the cloth can sway. In structures, a chest touching a class banner gets that
 * class's loot.
 */
public class ClassBannerBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final VoxelShape POLE = Block.box(6, 0, 6, 10, 16, 10);
    /** the wall is on the south side for a banner facing north */
    private static final VoxelShape WALL_N = Block.box(1, 0, 13, 15, 16, 16), WALL_S = Block.box(1, 0, 0, 15, 16, 3),
            WALL_W = Block.box(13, 0, 1, 16, 16, 15), WALL_E = Block.box(0, 0, 1, 3, 16, 15);
    public final String cls;
    public final boolean wall;

    public ClassBannerBlock(String cls, boolean wall, Properties p) {
        super(p);
        this.cls = cls; this.wall = wall;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** the rig/texture name, e.g. "warrior_banner" or "warrior_wall_banner" */
    public String modelName() { return cls + (wall ? "_wall_banner" : "_banner"); }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new ClassBannerBlock(cls, wall, p)); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (!wall) return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        Direction face = ctx.getClickedFace();
        return face.getAxis().isHorizontal() ? defaultBlockState().setValue(FACING, face) : null;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (!wall) return POLE;
        return switch (s.getValue(FACING)) {
            case SOUTH -> WALL_S;
            case WEST -> WALL_W;
            case EAST -> WALL_E;
            default -> WALL_N;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) { return wall ? Shapes.empty() : POLE; }

    @Override
    protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    public static class Entity extends BlockEntity {
        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.BANNER_BE.get(), pos, state); }
    }
}
