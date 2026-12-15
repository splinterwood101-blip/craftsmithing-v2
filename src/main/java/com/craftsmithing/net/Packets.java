package com.craftsmithing.net;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.ModRegistry;
import com.craftsmithing.playerclass.PlayerClass;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Messages between game and server for the class system. */
public final class Packets {
    /** Server -> player: your class ("" = none yet). If open is true, show the class picker. */
    public record ClassInfo(String classId, boolean open) implements CustomPacketPayload {
        public static final Type<ClassInfo> TYPE = new Type<>(Craftsmithing.id("class_info"));
        public static final StreamCodec<ByteBuf, ClassInfo> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ClassInfo::classId, ByteBufCodecs.BOOL, ClassInfo::open, ClassInfo::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Player -> server: I pick this class. Only works once. */
    public record ChooseClass(String classId) implements CustomPacketPayload {
        public static final Type<ChooseClass> TYPE = new Type<>(Craftsmithing.id("choose_class"));
        public static final StreamCodec<ByteBuf, ChooseClass> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ChooseClass::classId, ChooseClass::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Player -> server: switch the summoning altar between its parts tab and its bind tab. */
    /** server → client: the player's mana and how much they can hold */
    public record ManaSync(float mana, float max) implements CustomPacketPayload {
        public static final Type<ManaSync> TYPE = new Type<>(Craftsmithing.id("mana"));
        public static final StreamCodec<ByteBuf, ManaSync> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, ManaSync::mana, ByteBufCodecs.FLOAT, ManaSync::max, ManaSync::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** client → server: pick spell slot i on the casting tool in the main hand */
    public record SelectSpell(int slot) implements CustomPacketPayload {
        public static final Type<SelectSpell> TYPE = new Type<>(Craftsmithing.id("select_spell"));
        public static final StreamCodec<ByteBuf, SelectSpell> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SelectSpell::slot, SelectSpell::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** client → server: the concept research mini game ended; held is the share of the time the thought was held */
    public record ResearchResult(float held) implements CustomPacketPayload {
        public static final Type<ResearchResult> TYPE = new Type<>(Craftsmithing.id("research_result"));
        public static final StreamCodec<ByteBuf, ResearchResult> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, ResearchResult::held, ResearchResult::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** server → client: you started (true) or stopped (false) training at a training yard */
    public record TrainingState(boolean active) implements CustomPacketPayload {
        public static final Type<TrainingState> TYPE = new Type<>(Craftsmithing.id("training_state"));
        public static final StreamCodec<ByteBuf, TrainingState> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, TrainingState::active, TrainingState::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** client → server: Escape was pressed, stop training */
    public record StopTraining(boolean unused) implements CustomPacketPayload {
        public static final Type<StopTraining> TYPE = new Type<>(Craftsmithing.id("stop_training"));
        public static final StreamCodec<ByteBuf, StopTraining> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, StopTraining::unused, StopTraining::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** server → client: Treat Time at a bounding station. phase 0 = over (close the screen), 1 = it wants treat
     *  `wanted` (an index into Bonding.FOODS/MATERIALS) and you have `ticks` to pick from options o0-o2, 2 = picked/missed, wait */
    public record BondState(int phase, int wanted, int o0, int o1, int o2, int ticks, boolean golem) implements CustomPacketPayload {
        public static final Type<BondState> TYPE = new Type<>(Craftsmithing.id("bond_state"));
        public static final StreamCodec<ByteBuf, BondState> CODEC = StreamCodec.of((buf, v) -> {
            buf.writeByte(v.phase); buf.writeByte(v.wanted); buf.writeByte(v.o0); buf.writeByte(v.o1); buf.writeByte(v.o2);
            buf.writeInt(v.ticks); buf.writeBoolean(v.golem);
        }, buf -> new BondState(buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readInt(), buf.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** server → client: player `entity` hit something with a harvester tool: play attack animation `anim` */
    public record ToolAnim(int entity, String anim) implements CustomPacketPayload {
        public static final Type<ToolAnim> TYPE = new Type<>(Craftsmithing.id("tool_anim"));
        public static final StreamCodec<ByteBuf, ToolAnim> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ToolAnim::entity, ByteBufCodecs.STRING_UTF8, ToolAnim::anim, ToolAnim::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** client → server: I swung my harvester tool and played attack animation `anim`: show the others */
    public record ToolSwing(String anim) implements CustomPacketPayload {
        public static final Type<ToolSwing> TYPE = new Type<>(Craftsmithing.id("tool_swing"));
        public static final StreamCodec<ByteBuf, ToolSwing> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ToolSwing::anim, ToolSwing::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** server → client: you just sat down at a bounding station: turn to look at your minion */
    public record BondLook(float yaw, float pitch) implements CustomPacketPayload {
        public static final Type<BondLook> TYPE = new Type<>(Craftsmithing.id("bond_look"));
        public static final StreamCodec<ByteBuf, BondLook> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, BondLook::yaw, ByteBufCodecs.FLOAT, BondLook::pitch, BondLook::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** client → server: picked treat option 0-2 */
    public record BondPick(int option) implements CustomPacketPayload {
        public static final Type<BondPick> TYPE = new Type<>(Craftsmithing.id("bond_pick"));
        public static final StreamCodec<ByteBuf, BondPick> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, BondPick::option, BondPick::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** client → server: R with a spewer in hand: swap between sucking and firing */
    public record SpewerMode(boolean unused) implements CustomPacketPayload {
        public static final Type<SpewerMode> TYPE = new Type<>(Craftsmithing.id("spewer_mode"));
        public static final StreamCodec<ByteBuf, SpewerMode> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, SpewerMode::unused, SpewerMode::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** client → server: Escape was pressed, stop Treat Time */
    public record StopBonding(boolean unused) implements CustomPacketPayload {
        public static final Type<StopBonding> TYPE = new Type<>(Craftsmithing.id("stop_bonding"));
        public static final StreamCodec<ByteBuf, StopBonding> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, StopBonding::unused, StopBonding::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** server -> player: creatures you've seen (all of them on joining; fresh = just spotted, so say so) */
    public record BestiarySeen(java.util.List<String> ids, boolean fresh) implements CustomPacketPayload {
        public static final Type<BestiarySeen> TYPE = new Type<>(Craftsmithing.id("bestiary_seen"));
        public static final StreamCodec<ByteBuf, BestiarySeen> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), BestiarySeen::ids, ByteBufCodecs.BOOL, BestiarySeen::fresh, BestiarySeen::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(ClassInfo.TYPE, ClassInfo.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientClass.receive(p)));
        r.playToClient(BestiarySeen.TYPE, BestiarySeen.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientBestiary.receive(p)));
        r.playToClient(ManaSync.TYPE, ManaSync.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientMana.receive(p)));
        r.playToClient(TrainingState.TYPE, TrainingState.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientTraining.receive(p.active())));
        r.playToServer(StopTraining.TYPE, StopTraining.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) { com.craftsmithing.training.Training.stop(sp); com.craftsmithing.harvest.Harvesting.stop(sp); }
        }));
        r.playToClient(BondState.TYPE, BondState.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientBonding.receive(p)));
        r.playToClient(ToolAnim.TYPE, ToolAnim.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ToolAnims.play(p.entity(), p.anim())));
        r.playToServer(ToolSwing.TYPE, ToolSwing.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.craftsmithing.item.ToolCombos.swung(sp, p.anim());
        }));
        r.playToClient(BondLook.TYPE, BondLook.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientBonding.look(p.yaw(), p.pitch())));
        r.playToServer(BondPick.TYPE, BondPick.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            var be = com.craftsmithing.bonding.Bonding.station(ctx.player());
            if (be != null) be.pick(ctx.player(), p.option());
        }));
        r.playToServer(StopBonding.TYPE, StopBonding.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            var be = com.craftsmithing.bonding.Bonding.station(ctx.player());
            if (be != null) be.stop();
        }));
        r.playToServer(ResearchResult.TYPE, ResearchResult.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player().containerMenu instanceof com.craftsmithing.menu.ResearchMenu m) m.finish(Math.max(0, Math.min(1, p.held())));
        }));
        r.playToServer(SelectSpell.TYPE, SelectSpell.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            net.minecraft.world.item.ItemStack s = sp.getMainHandItem();
            if (!(s.getItem() instanceof com.craftsmithing.item.GloveItem) || p.slot() < 0 || p.slot() >= com.craftsmithing.item.GloveItem.SLOTS) return;
            com.craftsmithing.item.GloveItem.select(s, p.slot());
            String slot = com.craftsmithing.item.GloveItem.spells(s).get(p.slot());
            com.craftsmithing.spell.Spell spell = com.craftsmithing.spell.Spell.ofSlot(slot);
            sp.displayClientMessage(spell == null ? net.minecraft.network.chat.Component.translatable("screen.craftsmithing.empty_slot")
                    : spell.displayName(com.craftsmithing.spell.Spell.conceptOfSlot(slot)).copy().withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
        }));
        r.playToServer(SpewerMode.TYPE, SpewerMode.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.craftsmithing.item.SpewerItem.toggle(sp);
        }));
        r.playToServer(ChooseClass.TYPE, ChooseClass.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) choose(sp, p.classId());
        }));
    }

    public static void sync(ServerPlayer p, boolean openIfNone) {
        String c = p.getData(ModRegistry.PLAYER_CLASS.get());
        PacketDistributor.sendToPlayer(p, new ClassInfo(c, openIfNone && c.isEmpty()));
    }

    private static void choose(ServerPlayer p, String id) {
        PlayerClass c = PlayerClass.byId(id);
        if (c == null || !p.getData(ModRegistry.PLAYER_CLASS.get()).isEmpty()) return; // one pick only
        p.setData(ModRegistry.PLAYER_CLASS.get(), c.id);
        for (ItemStack s : c.starterItems()) if (!p.getInventory().add(s)) p.drop(s, false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.0f);
        sync(p, false);
    }

    private Packets() {}
}
