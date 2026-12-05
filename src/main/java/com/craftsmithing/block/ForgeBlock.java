package com.craftsmithing.block;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.forge.ForgeLayout;
import com.craftsmithing.forge.Metal;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The heart of a built tier 1 forge, where the blast furnace was. It holds the items to melt, the lava, the molten
 * metal and the three moulds, and draws the whole forge (client/ForgeRenderer). The other blocks are ForgePartBlocks.
 */
public class ForgeBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final MapCodec<ForgeBlock> CODEC = simpleCodec(ForgeBlock::new);

    public ForgeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.block(); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModRegistry.FORGE_BE.get(), (l, p, s, be) -> be.tick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return open(level, pos, player);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                                  net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (stack.is(ModRegistry.PART_MOULD.get())) { openCasting(level, pos, player); return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide); }
        return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** right-clicked with a part mould: the casting screen */
    public static void openCasting(Level level, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer sp)
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new com.craftsmithing.menu.CastingMenu(id, inv, pos), Component.translatable("container.craftsmithing.casting")),
                    buf -> buf.writeBlockPos(pos));
    }

    public static InteractionResult open(Level level, BlockPos pos, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp)
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new com.craftsmithing.menu.ForgeMenu(id, inv, pos), Component.translatable("container.craftsmithing.forge")),
                    buf -> buf.writeBlockPos(pos));
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock())) ForgeLayout.unform(level, pos, pos);
        super.onRemove(state, level, pos, now, moved);
    }

    /** a mould: what's in it and when it was poured */
    public static final class Mould {
        public Metal metal; public long pouredAt;
        /** a part mould sits in it (cast from the casting screen), or null for a plain ingot/block mould */
        @org.jetbrains.annotations.Nullable public com.craftsmithing.part.PartType part;
        public boolean empty() { return metal == null; }
        /** what comes out once it's set */
        public java.util.List<ItemStack> result(int i) {
            if (part != null) return java.util.List.of(part.make(com.craftsmithing.part.PartMaterial.ofMetal(metal)), new ItemStack(ModRegistry.PART_MOULD.get()));
            return java.util.List.of(new ItemStack(i == 0 ? metal.block() : metal.ingot()));
        }
    }

    public static class Entity extends BlockEntity {
        public static final int INPUTS = 12, FUEL = 12, SLOTS = 13;
        public static final int CAPACITY = 36 * Metal.INGOT;
        public static final int LAVA_TICKS = 16000;
        /** how long metal pours into a mould, then how long it takes to cool (ingot, block) */
        public static final int POUR = 20, COOL_INGOT = 60, COOL_BLOCK = 120;

        private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
            @Override public boolean isItemValid(int slot, ItemStack s) { return slot == FUEL ? s.is(Items.LAVA_BUCKET) : Metal.melt(s) != null; }
            @Override protected void onContentsChanged(int slot) { setChanged(); }
        };
        /** molten metal, bottom first: the bottom one pours next */
        public final List<Stack> tank = new ArrayList<>();
        public final Mould[] moulds = {new Mould(), new Mould(), new Mould()};
        private final int[] progress = new int[INPUTS];
        private int burn, burnMax = 1;
        @Nullable private BlockState[] originals;

        public static final class Stack {
            public final Metal metal; public int amount;
            public Stack(Metal metal, int amount) { this.metal = metal; this.amount = amount; }
        }

        /** for the menu: 0 burn, 1 burnMax, 2 the furthest melting progress (0-100) */
        public final ContainerData data = new ContainerData() {
            @Override public int get(int i) {
                return switch (i) { case 0 -> burn; case 1 -> burnMax; default -> furthest(); };
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return 3; }
        };

        public Entity(BlockPos pos, BlockState state) { super(ModRegistry.FORGE_BE.get(), pos, state); }

        public ItemStackHandler items() { return items; }
        public BlockState[] originals() { return originals; }
        public Direction facing() { return getBlockState().hasProperty(FACING) ? getBlockState().getValue(FACING) : null; }
        public void formed(BlockState[] was) { originals = was; setChanged(); }
        public int total() { int t = 0; for (Stack s : tank) t += s.amount; return t; }

        private int furthest() {
            int best = 0;
            for (int i = 0; i < INPUTS; i++) {
                Metal.Melt m = Metal.melt(items.getStackInSlot(i));
                if (m != null) best = Math.max(best, progress[i] * 100 / Metal.meltTicks(m.amount()));
            }
            return best;
        }

        void tick() {
            if (level == null) return;
            boolean wasLit = burn > 0;
            boolean changed = false;
            if (burn > 0) burn--;
            if (burn == 0 && wantsHeat() && items.getStackInSlot(FUEL).is(Items.LAVA_BUCKET)) {
                burn = burnMax = LAVA_TICKS;
                items.setStackInSlot(FUEL, new ItemStack(Items.BUCKET));
                level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.7f, 0.8f);
            }
            for (int i = 0; i < INPUTS; i++) {
                ItemStack s = items.getStackInSlot(i);
                Metal.Melt m = Metal.melt(s);
                if (m == null || burn == 0 || total() + m.amount() > CAPACITY) { if (m == null) progress[i] = 0; continue; }
                if (++progress[i] >= Metal.meltTicks(m.amount())) {
                    progress[i] = 0;
                    s.shrink(1); items.setStackInSlot(i, s);
                    add(m.metal(), m.amount());
                    changed = true;
                }
            }
            boolean lit = burn > 0;
            if (lit != wasLit) level.setBlock(worldPosition, getBlockState().setValue(LIT, lit), Block.UPDATE_ALL);
            if (lit && level.random.nextInt(80) == 0) level.playSound(null, worldPosition, SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 0.4f, 0.9f);
            if (changed) sync();
            setChanged();
        }

        private boolean wantsHeat() {
            for (int i = 0; i < INPUTS; i++) { Metal.Melt m = Metal.melt(items.getStackInSlot(i)); if (m != null && total() + m.amount() <= CAPACITY) return true; }
            return false;
        }

        private void add(Metal metal, int amount) {
            for (Stack s : tank) if (s.metal == metal) { s.amount += amount; return; }
            tank.add(new Stack(metal, amount));
        }

        /** the menu's buttons: a metal's layer number moves it to the bottom, so it pours next */
        public void button(int id) {
            if (id > 0 && id < tank.size()) { tank.add(0, tank.remove(id)); sync(); }
            else if (id == 0 && tank.size() > 1) { tank.add(tank.remove(0)); sync(); }
        }

        // ---------- moulds ----------
        public static int cool(int mould) { return mould == 0 ? COOL_BLOCK : COOL_INGOT; }
        public static int need(int mould) { return mould == 0 ? Metal.BLOCK : Metal.INGOT; }
        /** 0 empty, 1 pouring, 2 cooling, 3 ready to take */
        public int phase(int i, long now) {
            Mould m = moulds[i];
            if (m.empty()) return 0;
            long t = now - m.pouredAt;
            return t < POUR ? 1 : t < POUR + cool(i) ? 2 : 3;
        }

        public void useMould(int i, Player player) {
            if (level == null) return;
            Mould m = moulds[i];
            int phase = phase(i, level.getGameTime());
            if (phase == 3) {
                for (ItemStack out : m.result(i)) if (!player.getInventory().add(out)) player.drop(out, false);
                m.metal = null; m.part = null;
                level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6f, 0.9f);
                sync();
                return;
            }
            if (phase != 0) { player.displayClientMessage(Component.translatable("message.craftsmithing.forge.cooling"), true); return; }
            if (tank.isEmpty()) { player.displayClientMessage(Component.translatable("message.craftsmithing.forge.empty"), true); return; }
            Stack bottom = tank.get(0);
            if (bottom.amount < need(i)) {
                player.displayClientMessage(Component.translatable(i == 0 ? "message.craftsmithing.forge.not_enough_block" : "message.craftsmithing.forge.not_enough_ingot",
                        Component.translatable("metal.craftsmithing." + bottom.metal.id)), true);
                return;
            }
            bottom.amount -= need(i);
            if (bottom.amount == 0) tank.remove(0);
            m.metal = bottom.metal; m.pouredAt = level.getGameTime();
            level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.8f, 1.2f);
            level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.4f);
            sync();
        }

        /** the forge is being taken apart: items and finished moulds come out; molten metal is lost */
        public void spill(Level level, BlockPos pos) {
            for (int i = 0; i < SLOTS; i++) Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), items.getStackInSlot(i));
            for (int i = 0; i < 3; i++) {
                if (phase(i, level.getGameTime()) == 3) for (ItemStack s : moulds[i].result(i)) Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), s);
                else if (moulds[i].part != null) Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), new ItemStack(ModRegistry.PART_MOULD.get()));
            }
        }

        /**
         * Casting a part: the part mould goes into an empty casting bench (an ingot mould first, else the block mould)
         * and the given metal fills it. Returns the bench used, or -1 if they're all busy.
         */
        public int castPart(com.craftsmithing.part.PartType t, Metal metal) {
            if (level == null) return -1;
            for (int i : new int[]{1, 2, 0}) {
                if (!moulds[i].empty()) continue;
                moulds[i].metal = metal; moulds[i].part = t; moulds[i].pouredAt = level.getGameTime();
                level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.8f, 1.2f);
                level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.4f);
                sync();
                return i;
            }
            return -1;
        }

        public boolean benchFree() { for (Mould m : moulds) if (m.empty()) return true; return false; }

        private void sync() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        // ---------- saving ----------
        private void writeShared(CompoundTag t) {
            ListTag tl = new ListTag();
            for (Stack s : tank) { CompoundTag c = new CompoundTag(); c.putString("metal", s.metal.id); c.putInt("amount", s.amount); tl.add(c); }
            t.put("tank", tl);
            ListTag ml = new ListTag();
            for (Mould m : moulds) { CompoundTag c = new CompoundTag(); if (m.metal != null) { c.putString("metal", m.metal.id); c.putLong("at", m.pouredAt); if (m.part != null) c.putString("part", m.part.id); } ml.add(c); }
            t.put("moulds", ml);
        }

        private void readShared(CompoundTag t) {
            tank.clear();
            for (Tag e : t.getList("tank", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) e; Metal m = Metal.byId(c.getString("metal"));
                if (m != null) tank.add(new Stack(m, c.getInt("amount")));
            }
            ListTag ml = t.getList("moulds", Tag.TAG_COMPOUND);
            for (int i = 0; i < 3; i++) {
                CompoundTag c = i < ml.size() ? ml.getCompound(i) : new CompoundTag();
                moulds[i].metal = Metal.byId(c.getString("metal")); moulds[i].pouredAt = c.getLong("at");
                moulds[i].part = null;
                for (com.craftsmithing.part.PartType pt : com.craftsmithing.part.PartType.values()) if (pt.id.equals(c.getString("part"))) moulds[i].part = pt;
            }
        }

        @Override
        protected void saveAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.saveAdditional(t, reg);
            t.put("items", items.serializeNBT(reg));
            t.putInt("burn", burn); t.putInt("burnMax", burnMax);
            t.putIntArray("progress", progress);
            writeShared(t);
            if (originals != null) {
                ListTag ol = new ListTag();
                for (BlockState s : originals) ol.add(NbtUtils.writeBlockState(s == null ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : s));
                t.put("originals", ol);
            }
        }

        @Override
        protected void loadAdditional(CompoundTag t, HolderLookup.Provider reg) {
            super.loadAdditional(t, reg);
            if (t.contains("items")) items.deserializeNBT(reg, t.getCompound("items"));
            burn = t.getInt("burn"); burnMax = Math.max(1, t.getInt("burnMax"));
            int[] p = t.getIntArray("progress");
            System.arraycopy(p, 0, progress, 0, Math.min(p.length, INPUTS));
            readShared(t);
            if (t.contains("originals")) {
                ListTag ol = t.getList("originals", Tag.TAG_COMPOUND);
                originals = new BlockState[ol.size()];
                var blocks = reg.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK);
                for (int i = 0; i < ol.size(); i++) originals[i] = NbtUtils.readBlockState(blocks, ol.getCompound(i));
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider reg) { CompoundTag t = new CompoundTag(); writeShared(t); return t; }

        @Override
        public void handleUpdateTag(CompoundTag t, HolderLookup.Provider reg) { readShared(t); }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

        @Override
        public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider reg) { readShared(pkt.getTag()); }
    }
}
