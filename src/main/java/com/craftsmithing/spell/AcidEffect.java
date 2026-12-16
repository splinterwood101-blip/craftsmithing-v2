package com.craftsmithing.spell;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Acid, from a sludge's bite: a little burning damage for a second or two. */
public class AcidEffect extends MobEffect {
    public AcidEffect() { super(MobEffectCategory.HARMFUL, 0x7FBF2A); }

    @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return duration % 15 == 0; }

    @Override
    public boolean applyEffectTick(LivingEntity e, int amplifier) {
        e.hurt(e.damageSources().magic(), 1.0f);
        return true;
    }
}
