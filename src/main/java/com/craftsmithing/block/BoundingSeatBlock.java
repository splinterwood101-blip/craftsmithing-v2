package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.bonding.BondLayout;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The player's seat of a bounding station: invisible (the minion's seat draws the whole mat). */
public class BoundingSeatBlock extends BaseEntityBlock {
    public static final MapCodec<BoundingSeatBlock> CODEC = simpleCodec(BoundingSeatBlock::new);

    public BoundingSeatBlock(Properties p) { super(p); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return BoundingStationBlock.SEAT; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e && e.controller != null
                && level.getBlockEntity(e.controller) instanceof BoundingStationBlock.Entity be) be.start(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Entity e && e.controller != null) BondLayout.unform(level, e.controller, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    public static class Entity extends BlockEntity {
        @Nullable BlockPos controller;

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.BOUNDING_SEAT_BE.get(), pos, state); }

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
