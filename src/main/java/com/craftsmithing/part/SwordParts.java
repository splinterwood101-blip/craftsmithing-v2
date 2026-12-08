package com.craftsmithing.part;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Stored on a finished weapon or tool: what each of its three parts is made of.
 * Sword: blade, hilt, grip. Pickaxe: head, binding, rod. Bow: limbs, string (a StringMaterial id), grip (in the same three places).
 */
public record SwordParts(String blade, String hilt, String grip) {
    public static final Codec<SwordParts> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("blade").forGetter(SwordParts::blade),
            Codec.STRING.fieldOf("hilt").forGetter(SwordParts::hilt),
            Codec.STRING.fieldOf("grip").forGetter(SwordParts::grip)).apply(i, SwordParts::new));
    public static final StreamCodec<ByteBuf, SwordParts> STREAM = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SwordParts::blade, ByteBufCodecs.STRING_UTF8, SwordParts::hilt,
            ByteBufCodecs.STRING_UTF8, SwordParts::grip, SwordParts::new);

    public PartMaterial bladeMat() { return PartMaterial.byId(blade); }
    public PartMaterial hiltMat() { return PartMaterial.byId(hilt); }
    public PartMaterial gripMat() { return PartMaterial.byId(grip); }
    public SwordStats stats() { return SwordStats.of(bladeMat(), hiltMat(), gripMat()); }
    public PickaxeStats pickaxeStats() { return PickaxeStats.of(bladeMat(), hiltMat(), gripMat()); }
    public PickaxeStats toolStats(com.craftsmithing.item.ToolKind k) { return PickaxeStats.of(k, bladeMat(), hiltMat(), gripMat()); }
    public BowStats bowStats() { return BowStats.of(bladeMat(), gripMat()); }
}
