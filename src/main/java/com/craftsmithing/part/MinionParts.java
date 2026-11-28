package com.craftsmithing.part;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Stored on a summon staff once a Material Man is bound to it at the summoning altar: what his three parts are made of. */
public record MinionParts(String mind, String foundation, String limbs) {
    public static final Codec<MinionParts> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("mind").forGetter(MinionParts::mind),
            Codec.STRING.fieldOf("foundation").forGetter(MinionParts::foundation),
            Codec.STRING.fieldOf("limbs").forGetter(MinionParts::limbs)).apply(i, MinionParts::new));
    public static final StreamCodec<ByteBuf, MinionParts> STREAM = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, MinionParts::mind, ByteBufCodecs.STRING_UTF8, MinionParts::foundation,
            ByteBufCodecs.STRING_UTF8, MinionParts::limbs, MinionParts::new);

    public PartMaterial mindMat() { return PartMaterial.byId(mind); }
    public PartMaterial foundationMat() { return PartMaterial.byId(foundation); }
    public PartMaterial limbsMat() { return PartMaterial.byId(limbs); }
    public SummonStats.Minion stats(float damageBonus) { return SummonStats.minion(mindMat(), foundationMat(), limbsMat(), damageBonus); }
}
