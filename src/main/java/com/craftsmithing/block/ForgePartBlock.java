package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.forge.ForgeLayout;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Every block of a built forge except its heart (ForgeBlock): invisible, since the heart draws the whole forge. */
public class ForgePartBlock extends BaseEntityBlock {
    /** 0 a full block, 1 the block mould, 2 an ingot mould */
    public static final IntegerProperty SHAPE = IntegerProperty.create("shape", 0, 2);
    public static final MapCodec<ForgePartBlock> CODEC = simpleCodec(ForgePartBlock::new);
    private static final VoxelShape INGOT_MOULD = Block.box(0, 0, 0, 16, 13, 16);

    public ForgePartBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(SHAPE, 0)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(SHAPE); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(SHAPE) == 2 ? INGOT_MOULD : Shapes.block(); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Nullable
    private static ForgeBlock.Entity forge(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof Entity e && e.controller != null && level.getBlockEntity(e.controller) instanceof ForgeBlock.Entity f) return f;
        return null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(com.craftsmithing.ModRegistry.PART_MOULD.get())) {
            ForgeBlock.Entity f = forge(level, pos);
            if (f != null && !level.isClientSide) ForgeBlock.openCasting(level, f.getBlockPos(), player);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (state.getValue(SHAPE) == 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            ForgeBlock.Entity f = forge(level, pos);
            if (f != null && f.facing() != null) {
                ForgeLayout.Cell c = ForgeLayout.cellAt(f.getBlockPos(), f.facing(), pos);
                if (c != null && c.role().mould()) f.useMould(c.role().mouldIndex(), player);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof Entity e && e.controller != null) return ForgeBlock.open(level, e.controller, player);
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Entity e && e.controller != null) ForgeLayout.unform(level, e.controller, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    public static class Entity extends BlockEntity {
        @Nullable BlockPos controller;

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.FORGE_PART_BE.get(), pos, state); }

        public void setController(BlockPos p) { controller = p; setChanged(); }
        @Nullable public BlockPos controller() { return controller; }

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

        @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg) { return saveWithoutMetadata(reg); }
        @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
