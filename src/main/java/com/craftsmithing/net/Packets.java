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
    public record AltarTab(boolean bind) implements CustomPacketPayload {
        public static final Type<AltarTab> TYPE = new Type<>(Craftsmithing.id("altar_tab"));
        public static final StreamCodec<ByteBuf, AltarTab> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, AltarTab::bind, AltarTab::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(ClassInfo.TYPE, ClassInfo.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.craftsmithing.client.ClientClass.receive(p)));
        r.playToServer(ChooseClass.TYPE, ChooseClass.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) choose(sp, p.classId());
        }));
        r.playToServer(AltarTab.TYPE, AltarTab.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            net.minecraft.world.inventory.ContainerLevelAccess access = null;
            if (sp.containerMenu instanceof com.craftsmithing.menu.ClassStationMenu m && m.kind == com.craftsmithing.block.StationBlock.Kind.ALTAR) access = m.access();
            else if (sp.containerMenu instanceof com.craftsmithing.menu.AltarBindMenu m) access = m.access();
            if (access == null) return;
            net.minecraft.world.inventory.ContainerLevelAccess a = access;
            a.execute((level, pos) -> sp.openMenu(p.bind() ? com.craftsmithing.block.StationBlock.altarBind(a) : com.craftsmithing.block.StationBlock.altarParts(a)));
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
