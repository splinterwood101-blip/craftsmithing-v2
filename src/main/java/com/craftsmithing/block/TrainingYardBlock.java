package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.training.Training;
import com.craftsmithing.training.YardLayout;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The training dummy's post, where the fence post was: it draws the whole dummy (client/TrainingYardRenderer) and runs
 * the training. The dummy's other blocks are YardPartBlocks; the floor under it stays as it was.
 */
public class TrainingYardBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final MapCodec<TrainingYardBlock> CODEC = simpleCodec(TrainingYardBlock::new);
    private static final VoxelShape POST = Block.box(5, 0, 5, 11, 16, 11);

    public TrainingYardBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return POST; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModRegistry.TRAINING_YARD_BE.get(), (l, p, s, be) -> be.tick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(level, pos, player, hand);
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity be) be.start(player);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** right-clicking any block of the dummy: start training, or (already training) let a bow draw as normal */
    public static ItemInteractionResult use(Level level, BlockPos post, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(post) instanceof Entity be)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (player.getUUID().equals(be.trainer)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) be.start(player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock())) YardLayout.unform(level, pos, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    public static class Entity extends BlockEntity {
        /** what the dummy is doing */
        public static final int NONE = 0, REST = 1, WINDUP = 2, BLOCKED = 3, MISSED = 4, TIRED = 5;
        /** its attacks: from its arm on model +x (attack_right), from the -x arm (attack_left), down the middle */
        public static final int PLUS = 0, MINUS = 1, MIDDLE = 2;
        /** ticks: the swing lands this long after the wind-up starts; the reactions last this long */
        public static final int SWING = 15, ATTACK_LEN = 20, BLOCKED_LEN = 16, TIRED_LEN = 60;

        @Nullable public UUID trainer;
        public int state = NONE, attack;
        public long stateAt;
        private int restFor;
        private boolean answered;
        @Nullable private BlockState[] originals;

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.TRAINING_YARD_BE.get(), pos, state); }

        public Direction facing() { return getBlockState().hasProperty(FACING) ? getBlockState().getValue(FACING) : null; }
        public BlockState[] originals() { return originals; }
        public void formed(BlockState[] was) { originals = was; setChanged(); }

        private void to(int s) {
            state = s; stateAt = level == null ? 0 : level.getGameTime(); answered = false;
            sync();
        }

        /** right-clicked with something: start training if it's a weapon you made */
        public void start(Player p) {
            if (level == null) return;
            if (trainer != null) {
                if (!trainer.equals(p.getUUID())) Training.say(p, "busy");
                return;
            }
            if (!Training.trainable(p.getMainHandItem())) { Training.say(p, "need_weapon"); return; }
            if (facing() == null || !YardLayout.floorWhole(level, worldPosition.below(), facing())) { Training.say(p, "floor"); return; }
            if (com.craftsmithing.mana.Mana.max(p) <= 0) { Training.dummySays(p, "rest"); return; }
            trainer = p.getUUID();
            restFor = 30;
            to(REST);
            Training.begin(p, worldPosition);
        }

        /** the trainer has had enough (Escape, walked off, put the weapon away, or worn out) */
        public void stop() {
            if (trainer != null && level != null && level.getPlayerByUUID(trainer) instanceof Player p) Training.end(p);
            trainer = null;
            to(NONE);
        }

        @Nullable private Player trainee() { return trainer == null || level == null ? null : level.getPlayerByUUID(trainer); }

        void tick() {
            if (trainer == null || level == null) return;
            Player p = trainee();
            if (p == null || !p.isAlive() || p.distanceToSqr(worldPosition.getCenter()) > 10 * 10 || !Training.trainable(p.getMainHandItem())) {
                if (state != TIRED) { stop(); return; }
            }
            long t = level.getGameTime() - stateAt;
            switch (state) {
                case REST -> {
                    if (p != null && com.craftsmithing.mana.Mana.max(p) <= 0) { to(TIRED); Training.dummySays(p, "rest"); return; }
                    if (t >= restFor) { attack = level.random.nextInt(3); to(WINDUP); }
                }
                case WINDUP -> {
                    if (t >= SWING && !answered && p != null) {   // too slow: the dummy's swing lands
                        answered = true;
                        Training.missed(p, "too_slow");
                        state = MISSED; sync();
                    }
                }
                case MISSED -> { if (t >= ATTACK_LEN) rest(); }
                case BLOCKED -> { if (t >= BLOCKED_LEN) rest(); }
                case TIRED -> { if (t >= TIRED_LEN) stop(); }
                default -> {}
            }
        }

        private void rest() { restFor = 18 + level.random.nextInt(22); to(REST); }

        /** the trainer hit the dummy on this side (PLUS, MINUS or MIDDLE) */
        public void hit(Player p, int side) {
            if (level == null || trainer == null || !trainer.equals(p.getUUID()) || state == TIRED) return;
            if (state == WINDUP && !answered) {
                answered = true;
                if (side == attack) {
                    Training.blocked(p);
                    to(BLOCKED);
                } else {
                    Training.missed(p, "wrong_side");
                    state = MISSED; sync();
                }
                return;
            }
            Training.swing(p);   // a swing when it isn't attacking just tires you
        }

        private void sync() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        private void writeShared(CompoundTag t) {
            if (trainer != null) t.putUUID("trainer", trainer);
            t.putInt("state", state); t.putInt("attack", attack); t.putLong("at", stateAt);
        }

        private void readShared(CompoundTag t) {
            trainer = t.hasUUID("trainer") ? t.getUUID("trainer") : null;
            state = t.getInt("state"); attack = t.getInt("attack"); stateAt = t.getLong("at");
        }

        @Override
        protected void saveAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.saveAdditional(t, reg);
            if (originals != null) {
                ListTag ol = new ListTag();
                for (BlockState s : originals) ol.add(NbtUtils.writeBlockState(s == null ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : s));
                t.put("originals", ol);
            }
        }

        @Override
        protected void loadAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.loadAdditional(t, reg);
            if (t.contains("originals")) {
                ListTag ol = t.getList("originals", Tag.TAG_COMPOUND);
                originals = new BlockState[ol.size()];
                var blocks = reg.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK);
                for (int i = 0; i < ol.size(); i++) originals[i] = NbtUtils.readBlockState(blocks, ol.getCompound(i));
            }
            if (t.contains("state")) readShared(t);   // only from the server's updates: training isn't saved
        }

        @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg) { CompoundTag t = new CompoundTag(); writeShared(t); return t; }
        @Override public void handleUpdateTag(CompoundTag t, HolderLookup.Provider reg) { readShared(t); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider reg) { readShared(pkt.getTag()); }
    }
}
