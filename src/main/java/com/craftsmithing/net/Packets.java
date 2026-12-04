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

    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(ClassInfo.TYPE, ClassInfo.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientClass.receive(p)));
        r.playToClient(ManaSync.TYPE, ManaSync.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientMana.receive(p)));
        r.playToClient(TrainingState.TYPE, TrainingState.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientTraining.receive(p.active())));
        r.playToServer(StopTraining.TYPE, StopTraining.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.craftsmithing.training.Training.stop(sp);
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
