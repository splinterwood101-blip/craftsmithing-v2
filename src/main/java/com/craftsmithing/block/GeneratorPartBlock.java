package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.harvest.GenLayout;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** A pillar (shape 0) or amber top (shape 1) of the resource generator: invisible, the node draws it all. */
public class GeneratorPartBlock extends BaseEntityBlock {
    public static final IntegerProperty SHAPE = IntegerProperty.create("shape", 0, 1);
    public static final MapCodec<GeneratorPartBlock> CODEC = simpleCodec(GeneratorPartBlock::new);
    private static final VoxelShape[] SHAPES = {Block.box(1, 0, 1, 15, 16, 15), Block.box(0, 0, 0, 16, 16, 16)};

    public GeneratorPartBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(SHAPE, 0)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(SHAPE); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(SHAPE)]; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Nullable public static BlockPos node(Level level, BlockPos pos) { return level.getBlockEntity(pos) instanceof Entity e ? e.controller : null; }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos node = node(level, pos);
        return node == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : AmberGeneratorBlock.use(level, node, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos node = node(level, pos);
        if (node != null && !level.isClientSide && level.getBlockEntity(node) instanceof AmberGeneratorBlock.Entity be) be.start(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Entity e && e.controller != null) GenLayout.unform(level, e.controller, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    public static class Entity extends BlockEntity {
        @Nullable BlockPos controller;

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.GENERATOR_PART_BE.get(), pos, state); }

        public void setController(BlockPos p) { controller = p; setChanged(); }

        @Override
        protected void saveAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.saveAdditional(t, reg);
            if (controller != null) t.put("controller", NbtUtils.writeBlockPos(controller));
        }

        @Override
        protected void loadAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.loadAdditional(t, reg);
            controller = NbtUtils.readBlockPos(t, "controller").orElse(null);
        }
    }
}
