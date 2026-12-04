package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.bonding.BondLayout;
import com.craftsmithing.bonding.Bonding;
import com.craftsmithing.entity.LesserGolem;
import com.craftsmithing.entity.MaterialMan;
import com.craftsmithing.mana.Mana;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * The minion's seat of a built bounding station: draws the mat (client/BoundingStationRenderer) and runs Treat Time.
 * The player's seat is a BoundingSeatBlock; the floor stays as it was.
 */
public class BoundingStationBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final MapCodec<BoundingStationBlock> CODEC = simpleCodec(BoundingStationBlock::new);
    public static final VoxelShape SEAT = Block.box(1, 0, 1, 15, 5, 15);

    public BoundingStationBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SEAT; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModRegistry.BOUNDING_STATION_BE.get(), (l, p, s, be) -> be.tick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity be) be.start(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                                  net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && !level.isClientSide && level.getBlockEntity(pos) instanceof Entity be) be.start(player);
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock())) BondLayout.unform(level, pos, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    public static class Entity extends BlockEntity {
        /** what's happening: nothing, waiting for a treat, eating, happy, upset (wrong or too slow) */
        public static final int NONE = 0, WANT = 1, EAT = 2, HAPPY = 3, WRONG = 4;
        public static final int EAT_LEN = 20, HAPPY_LEN = 20, WRONG_LEN = 30;

        @Nullable public UUID player, minion;
        public int phase = NONE;
        /** the treat it wants (an item id), shown floating over its head */
        public String wanted = "";
        private final int[] options = new int[3];
        private int wantedIndex;
        private long phaseAt, deadline;
        private int streak;
        private boolean wasSitting;
        @Nullable private UUID seat;
        @Nullable private net.minecraft.world.level.block.state.BlockState[] originals;

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.BOUNDING_STATION_BE.get(), pos, state); }

        public Direction facing() { return getBlockState().hasProperty(FACING) ? getBlockState().getValue(FACING) : null; }
        public BlockState[] originals() { return originals; }
        public void formed(BlockState[] was) { originals = was; setChanged(); }

        /** where the minion sits, and the way to the player's seat */
        private Vec3 seat() { return new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + 5 / 16.0, worldPosition.getZ() + 0.5); }

        @Nullable private TamableAnimal minionEntity() {
            return minion != null && level instanceof ServerLevel sl && sl.getEntity(minion) instanceof TamableAnimal t && t.isAlive() ? t : null;
        }

        @Nullable private Player playerEntity() { return player == null || level == null ? null : level.getPlayerByUUID(player); }

        public void start(Player p) {
            if (level == null || facing() == null) return;
            if (player != null) { if (!player.equals(p.getUUID())) Bonding.say(p, "busy"); return; }
            if (Bonding.station(p) != null) return;
            if (!BondLayout.floorWhole(level, worldPosition.relative(facing().getClockWise(), 1).below(), facing())) { Bonding.say(p, "floor"); return; }
            // the nearest Material Man or powered golem of theirs
            List<TamableAnimal> near = new ArrayList<>(level.getEntitiesOfClass(TamableAnimal.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(12),
                    t -> t.isAlive() && t.isOwnedBy(p) && (t instanceof MaterialMan || (t instanceof LesserGolem g && g.powered()))));
            if (near.isEmpty()) { Bonding.say(p, "no_minion"); return; }
            near.sort((a, b) -> Double.compare(a.distanceToSqr(seat()), b.distanceToSqr(seat())));
            TamableAnimal m = near.get(0);
            if (Mana.max(p) <= 0) { Bonding.minionSays(p, m, "tired"); return; }
            player = p.getUUID(); minion = m.getUUID(); streak = 0;
            Bonding.SESSIONS.put(player, worldPosition);
            float yaw = facing().getClockWise().toYRot();
            wasSitting = m.isOrderedToSit();
            m.setOrderedToSit(true);
            m.setInSittingPose(true);
            m.getNavigation().stop();
            m.setTarget(null);
            m.moveTo(seat().x, seat().y, seat().z, yaw, 0);
            m.setYBodyRot(yaw); m.setYHeadRot(yaw);
            level.playSound(null, worldPosition, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1f, 1f);
            sitDown(p, m);
            Bonding.say(p, "start", Bonding.name(m));
            newRound();
        }

        /** the player sits on their seat, turned to look at the minion and the treat over its head */
        private void sitDown(Player p, TamableAnimal m) {
            if (!(level instanceof ServerLevel sl) || !(p instanceof net.minecraft.server.level.ServerPlayer sp)) return;
            BlockPos chair = worldPosition.relative(facing().getClockWise(), 2);
            com.craftsmithing.entity.BondSeat s = ModRegistry.BOND_SEAT.get().create(sl);
            if (s == null) return;
            double sy = chair.getY() + 5 / 16.0;
            float yaw = facing().getCounterClockWise().toYRot();
            s.moveTo(chair.getX() + 0.5, sy, chair.getZ() + 0.5, yaw, 0);
            sl.addFreshEntity(s);
            p.stopRiding();
            p.startRiding(s, true);
            seat = s.getUUID();
            // from their eyes (sitting) to a bit above the minion's head, so the treat shows too
            double eye = sy - 0.6 + p.getEyeHeight();
            double dy = worldPosition.getY() + 1.5 - eye, dist = 2.0;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, dist));
            p.setYRot(yaw); p.setXRot(pitch); p.setYHeadRot(yaw);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new com.craftsmithing.net.Packets.BondLook(yaw, pitch));
        }

        @Nullable private net.minecraft.world.entity.Entity seatEntity() {
            return seat != null && level instanceof ServerLevel sl ? sl.getEntity(seat) : null;
        }

        public void stop() {
            Player p = playerEntity();
            TamableAnimal m = minionEntity();
            var s = seatEntity();
            if (s != null) { s.ejectPassengers(); s.discard(); }
            seat = null;
            if (m != null) { m.setOrderedToSit(wasSitting); m.setInSittingPose(wasSitting); setBond(m, 0); }
            if (p != null) Bonding.send(p, 0, 0, options, 0, false);
            if (player != null) Bonding.SESSIONS.remove(player);
            player = null; minion = null; phase = NONE; wanted = "";
            sync();
        }

        private static void setBond(TamableAnimal m, int state) {
            if (m instanceof MaterialMan mm) mm.setBond(state);
            else if (m instanceof LesserGolem g) g.setBond(state);
        }

        private void newRound() {
            Player p = playerEntity();
            TamableAnimal m = minionEntity();
            if (p == null || m == null || level == null) { stop(); return; }
            if (Mana.max(p) <= 0) { Bonding.minionSays(p, m, "tired"); stop(); return; }
            Mana.tire(p, Bonding.ROUND_COST);
            List<Item> treats = Bonding.treats(m);
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < treats.size(); i++) idx.add(i);
            Collections.shuffle(idx, new java.util.Random(level.random.nextLong()));
            for (int i = 0; i < 3; i++) options[i] = idx.get(i);
            wantedIndex = options[level.random.nextInt(3)];
            wanted = BuiltInRegistries.ITEM.getKey(treats.get(wantedIndex)).toString();
            int time = Math.max(50, 120 - 8 * streak);   // it gets more impatient the better you do
            deadline = level.getGameTime() + time;
            to(WANT, m);
            Bonding.send(p, 1, wantedIndex, options, time, m instanceof LesserGolem);
        }

        private void to(int ph, TamableAnimal m) {
            phase = ph; phaseAt = level == null ? 0 : level.getGameTime();
            setBond(m, ph);
            sync();
        }

        /** the player picked option i (0-2) on their screen */
        public void pick(Player p, int i) {
            TamableAnimal m = minionEntity();
            if (phase != WANT || m == null || player == null || !player.equals(p.getUUID()) || i < 0 || i > 2) return;
            Item treat = Bonding.treats(m).get(options[i]);
            if (!Bonding.take(p, treat)) { Bonding.say(p, "none_left"); return; }
            Bonding.send(p, 2, wantedIndex, options, 0, m instanceof LesserGolem);
            if (options[i] == wantedIndex) {
                int xp = Bonding.reward(p, m);
                streak++;
                level.playSound(null, worldPosition, m instanceof LesserGolem ? SoundEvents.IRON_GOLEM_REPAIR : SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.8f, 1.2f);
                if (xp >= 0) Bonding.say(p, m instanceof LesserGolem ? "right_core" : "right_staff", xp);
                to(EAT, m);
            } else miss(p, m, "wrong");
        }

        private void miss(Player p, TamableAnimal m, String why) {
            Mana.tire(p, Bonding.MISS_COST);
            streak = 0;
            level.playSound(null, worldPosition, SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.6f, 1.4f);
            Bonding.say(p, why);
            Bonding.send(p, 2, wantedIndex, options, 0, m instanceof LesserGolem);
            to(WRONG, m);
        }

        void tick() {
            if (player == null || level == null) return;
            Player p = playerEntity();
            TamableAnimal m = minionEntity();
            if (p == null || m == null || !p.isAlive() || p.distanceToSqr(worldPosition.getCenter()) > 8 * 8) { stop(); return; }
            // crouching gets them out of the seat, which stops the game too
            if (seat != null && (p.getVehicle() == null || !seat.equals(p.getVehicle().getUUID()))) { stop(); return; }
            // keep it in its seat
            if (m.position().distanceToSqr(seat()) > 0.04) m.teleportTo(seat().x, seat().y, seat().z);
            float yaw = facing().getClockWise().toYRot();
            m.setYRot(yaw); m.setYBodyRot(yaw); m.setYHeadRot(yaw);
            m.getNavigation().stop();
            long t = level.getGameTime() - phaseAt;
            switch (phase) {
                case WANT -> { if (level.getGameTime() >= deadline) miss(p, m, "too_slow"); }
                case EAT -> { if (t >= EAT_LEN) to(HAPPY, m); }
                case HAPPY -> { if (t >= HAPPY_LEN) newRound(); }
                case WRONG -> { if (t >= WRONG_LEN) newRound(); }
                default -> {}
            }
        }

        private void sync() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        private void writeShared(CompoundTag t) { t.putInt("phase", phase); t.putString("wanted", wanted); }
        private void readShared(CompoundTag t) { phase = t.getInt("phase"); wanted = t.getString("wanted"); }

        @Override
        protected void saveAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.saveAdditional(t, reg);
            if (originals != null) {
                ListTag ol = new ListTag();
                for (BlockState s : originals) ol.add(NbtUtils.writeBlockState(s == null ? net.minecraft.world.level.block.Blocks.WHITE_WOOL.defaultBlockState() : s));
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
            if (t.contains("phase")) readShared(t);
        }

        @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg) { CompoundTag t = new CompoundTag(); writeShared(t); return t; }
        @Override public void handleUpdateTag(CompoundTag t, HolderLookup.Provider reg) { readShared(t); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider reg) { readShared(pkt.getTag()); }
    }
}
