package com.craftsmithing.spell;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Rot: like wither, it eats away at living (and organic undead) flesh and can kill. Constructs and spirits are immune. */
public class RotEffect extends MobEffect {
    public RotEffect() { super(MobEffectCategory.HARMFUL, 0x66852C); }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        int every = 40 >> amplifier;
        return every <= 0 || duration % every == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity e, int amplifier) {
        if (!Concept.canRot(e)) return false;
        e.hurt(e.damageSources().wither(), 1.0f);
        return true;
    }
}
