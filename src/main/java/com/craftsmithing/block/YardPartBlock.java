package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.training.YardLayout;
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

/** The training dummy's body, arms and head: invisible, since the post (TrainingYardBlock) draws the whole dummy. */
public class YardPartBlock extends BaseEntityBlock {
    /** 0 body, 1 an arm across x, 2 an arm across z, 3 the head */
    public static final IntegerProperty SHAPE = IntegerProperty.create("shape", 0, 3);
    public static final MapCodec<YardPartBlock> CODEC = simpleCodec(YardPartBlock::new);
    private static final VoxelShape[] SHAPES = {
            Block.box(2, 0, 2, 14, 16, 14), Block.box(0, 6, 5, 16, 12, 11), Block.box(5, 6, 0, 11, 12, 16), Block.box(0, 0, 0, 16, 16, 16)};

    public YardPartBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(SHAPE, 0)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(SHAPE); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(SHAPE)]; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Nullable public static BlockPos post(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Entity e ? e.controller : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos post = post(level, pos);
        return post == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : TrainingYardBlock.use(level, post, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos post = post(level, pos);
        if (post != null && !level.isClientSide && level.getBlockEntity(post) instanceof TrainingYardBlock.Entity be) be.start(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Entity e && e.controller != null) YardLayout.unform(level, e.controller, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    public static class Entity extends BlockEntity {
        @Nullable BlockPos controller;

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.YARD_PART_BE.get(), pos, state); }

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

        @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg) { return saveWithoutMetadata(reg); }
        @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
