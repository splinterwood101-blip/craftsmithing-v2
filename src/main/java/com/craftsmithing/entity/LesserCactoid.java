package com.craftsmithing.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Lesser Cactoid: a cactus-looking slime from another dimension, found in plains by day in groups of three.
 * Neutral: it only bites back when hurt. Hitting it bare-handed pricks you. Organic, Corrupted Amber faction.
 */
public class LesserCactoid extends PathfinderMob {
    /** how long its bite lasts (its "attack" animation is 1 second) */
    public static final int ATTACK_TICKS = 20;
    /** client only: ticks left of the bite animation */
    public int attackAnim;

    public LesserCactoid(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); xpReward = 3; }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers()); // hit one and its group joins in
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, (byte) 4);
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) { attackAnim = ATTACK_TICKS; playSound(SoundEvents.SLIME_ATTACK, 1, 1.2f); }
        else super.handleEntityEvent(id);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (attackAnim > 0) attackAnim--;
    }

    /** spines: a bare-handed hit pricks the hitter */
    @Override
    public boolean hurt(DamageSource src, float amount) {
        boolean hit = super.hurt(src, amount);
        if (hit && !level().isClientSide && (src.is(DamageTypes.PLAYER_ATTACK) || src.is(DamageTypes.MOB_ATTACK))
                && src.getDirectEntity() instanceof LivingEntity l && l == src.getEntity() && l.getMainHandItem().isEmpty())
            l.hurt(damageSources().thorns(this), 1);
        return hit;
    }

    @Override public boolean removeWhenFarAway(double dist) { return false; } // stays put like farm animals
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SLIME_SQUISH_SMALL; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT_SMALL; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH_SMALL; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.3f, 1.2f); }

    /** on grass, in daylight */
    public static boolean canSpawn(EntityType<LesserCactoid> type, LevelAccessor level, MobSpawnType why, BlockPos pos, RandomSource r) {
        if (why == MobSpawnType.SPAWNER || why == MobSpawnType.SPAWN_EGG) return true;
        return level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON) && level.getRawBrightness(pos, 0) > 8;
    }
}
