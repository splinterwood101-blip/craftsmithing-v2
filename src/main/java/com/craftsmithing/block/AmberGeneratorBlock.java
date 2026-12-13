package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.harvest.GenLayout;
import com.craftsmithing.harvest.Harvesting;
import com.craftsmithing.mana.Mana;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** The gap of the resource generator: draws the whole thing (client/AmberGeneratorRenderer) and runs the harvesting game. */
public class AmberGeneratorBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final MapCodec<AmberGeneratorBlock> CODEC = simpleCodec(AmberGeneratorBlock::new);
    /** where the resource grows */
    public static final VoxelShape NODE = Block.box(3, 2, 3, 13, 14, 13);

    public AmberGeneratorBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return NODE; }
    @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return net.minecraft.world.phys.shapes.Shapes.empty(); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModRegistry.AMBER_GENERATOR_BE.get(), (l, p, s, be) -> be.tick());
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

    public static ItemInteractionResult use(Level level, BlockPos node, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(node) instanceof Entity be)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && !player.getUUID().equals(be.player)) be.start(player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock())) GenLayout.unform(level, pos, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    public static class Entity extends BlockEntity {
        /** nothing growing, growing, ripe (break it now!), crumbling (missed), harvested */
        public static final int NONE = 0, GROW = 1, RIPE = 2, CRUMBLE = 3, POP = 4;
        public static final int CRUMBLE_LEN = 20, POP_LEN = 10;

        @Nullable public UUID player;
        public int phase = NONE;
        /** the block growing (an item id) */
        public String growing = "";
        /** how long this grow and this ripe window last (synced so the client can draw the growth) */
        public int growLen = 40, ripeLen = 30;
        public long phaseAt;
        private int streak;
        @Nullable private Harvesting.Tool tool;
        @Nullable private BlockState[] originals;

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.AMBER_GENERATOR_BE.get(), pos, state); }

        public Direction facing() { return getBlockState().hasProperty(FACING) ? getBlockState().getValue(FACING) : null; }
        public BlockState[] originals() { return originals; }
        public void formed(BlockState[] was) { originals = was; setChanged(); }
        /** the perfect moment: the first third of the ripe window */
        public int peakLen() { return Math.max(4, ripeLen / 3); }

        @Nullable private Player playerEntity() { return player == null || level == null ? null : level.getPlayerByUUID(player); }

        public void start(Player p) {
            if (level == null || facing() == null) return;
            if (player != null) { if (!player.equals(p.getUUID())) Harvesting.say(p, "busy"); return; }
            Harvesting.Tool t = Harvesting.Tool.of(p.getMainHandItem());
            if (t == null) { Harvesting.say(p, "need_tool"); return; }
            if (!GenLayout.floorWhole(level, worldPosition.below(), facing())) { Harvesting.say(p, "floor"); return; }
            if (Mana.max(p) <= 0) { Harvesting.sayLoud(p, "tired"); return; }
            player = p.getUUID(); tool = t; streak = 0;
            Harvesting.begin(p, worldPosition);
            Harvesting.say(p, "start");
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1f, 1f);
            grow();
        }

        public void stop() {
            Player p = playerEntity();
            if (p != null) Harvesting.end(p);
            player = null; tool = null; growing = "";
            to(NONE);
        }

        private void to(int ph) {
            phase = ph; phaseAt = level == null ? 0 : level.getGameTime();
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        /** a new block starts growing: what it is depends on the tool in hand */
        private void grow() {
            Player p = playerEntity();
            if (p == null || level == null) { stop(); return; }
            if (Mana.max(p) <= 0) { Harvesting.sayLoud(p, "tired"); stop(); return; }
            Harvesting.Tool held = Harvesting.Tool.of(p.getMainHandItem());
            if (held != null) tool = held;
            Mana.tire(p, Harvesting.GROW_COST);
            Item it = tool.grows.get(level.random.nextInt(tool.grows.size()));
            growing = BuiltInRegistries.ITEM.getKey(it).toString();
            growLen = Math.max(20, 50 - 3 * streak);
            ripeLen = Math.max(10, 30 - 2 * streak);   // it gets quicker the better you do
            to(GROW);
        }

        public void hit(Player p) {
            if (level == null || !p.getUUID().equals(player)) return;
            if (phase != GROW && phase != RIPE) return;
            Harvesting.Tool held = Harvesting.Tool.of(p.getMainHandItem());
            if (held == null || held != tool) { miss(p, "wrong_tool"); return; }
            if (phase == GROW) { miss(p, "too_early"); return; }
            boolean perfect = level.getGameTime() - phaseAt < peakLen();
            Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(growing));
            boolean smash = tool == Harvesting.Tool.SLEDGEHAMMER; // a sledge only smashes: no drops
            if (!smash) drop(new ItemStack(it));
            int xp = Harvesting.reward(p.getMainHandItem());
            level.levelEvent(2001, worldPosition, Block.getId(Harvesting.shown(it)));
            if (perfect) {
                level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 1.4f);
                if (level instanceof ServerLevel sl) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_ON,
                        worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.5);
                if (smash) { xp = Harvesting.reward(p.getMainHandItem()); Harvesting.say(p, "perfect_smash", xp); } // a perfect smash: double XP
                else if (level.random.nextFloat() < 0.3f) {
                    Item luck = tool.lucky.get(level.random.nextInt(tool.lucky.size()));
                    drop(new ItemStack(luck));
                    Harvesting.say(p, "lucky", new ItemStack(luck).getHoverName(), xp);
                } else Harvesting.say(p, "perfect", xp);
            } else Harvesting.say(p, smash ? "smashed" : "harvested", xp);
            level.playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4f, 1.4f);
            streak++;
            to(POP);
        }

        private void drop(ItemStack s) {
            Player p = playerEntity();
            Vec3 at = Vec3.atCenterOf(worldPosition);
            ItemEntity e = new ItemEntity(level, at.x, at.y, at.z, s);
            if (p != null) e.setDeltaMovement(p.position().subtract(at).normalize().scale(0.2).add(0, 0.2, 0));
            e.setPickUpDelay(5);
            level.addFreshEntity(e);
        }

        private void miss(Player p, String why) {
            Mana.tire(p, Harvesting.MISS_COST);
            streak = 0;
            if (!growing.isEmpty()) level.levelEvent(2001, worldPosition, Block.getId(Harvesting.shown(BuiltInRegistries.ITEM.get(ResourceLocation.parse(growing)))));
            level.playSound(null, worldPosition, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 1f, 0.7f);
            Harvesting.say(p, why);
            to(CRUMBLE);
        }

        void tick() {
            if (player == null || level == null) return;
            Player p = playerEntity();
            if (p == null || !p.isAlive() || p.distanceToSqr(worldPosition.getCenter()) > 8 * 8) { stop(); return; }
            long t = level.getGameTime() - phaseAt;
            switch (phase) {
                case GROW -> { if (t >= growLen) { to(RIPE); level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.BLOCKS, 1f, 1.6f); } }
                case RIPE -> { if (t >= ripeLen) miss(p, "too_slow"); }
                case CRUMBLE -> { if (t >= CRUMBLE_LEN) grow(); }
                case POP -> { if (t >= POP_LEN) grow(); }
                default -> {}
            }
        }

        private void writeShared(CompoundTag t) {
            t.putInt("phase", phase); t.putString("growing", growing); t.putInt("growLen", growLen); t.putInt("ripeLen", ripeLen); t.putLong("phaseAt", phaseAt);
        }
        private void readShared(CompoundTag t) {
            phase = t.getInt("phase"); growing = t.getString("growing"); growLen = Math.max(1, t.getInt("growLen")); ripeLen = Math.max(1, t.getInt("ripeLen")); phaseAt = t.getLong("phaseAt");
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
                var blocks = reg.lookupOrThrow(Registries.BLOCK);
                for (int i = 0; i < ol.size(); i++) originals[i] = NbtUtils.readBlockState(blocks, ol.getCompound(i));
            }
            if (t.contains("phase")) readShared(t);
        }

        @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg) { CompoundTag t = new CompoundTag(); writeShared(t); return t; }
        @Override public void handleUpdateTag(CompoundTag t, HolderLookup.Provider reg) { readShared(t); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider reg) { readShared(pkt.getTag()); }
    }
}
