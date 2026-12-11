package com.craftsmithing.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Living Rock: a small stone creature with one big fist, found in caves above the deepslate. Attacks on sight.
 * Concrete (see the entity tag craftsmithing:concrete): slashes barely scratch it, picks and blunt weapons crack it.
 */
public class LivingRock extends Monster {
    /** how long its fist slam lasts (its "attack" animation is 1 second) */
    public static final int ATTACK_TICKS = 20;
    /** client only: ticks left of the slam animation */
    public int attackAnim;

    public LivingRock(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 5; }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 2).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, (byte) 4); // tells players' games to play the slam
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) { attackAnim = ATTACK_TICKS; playSound(SoundEvents.STONE_HIT, 1, 0.7f); }
        else super.handleEntityEvent(id);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (attackAnim > 0) attackAnim--;
    }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.STONE_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.STONE_BREAK; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.STONE_STEP, 0.4f, 0.8f); }

    /** in the dark, underground, between the deepslate and y=60 */
    public static boolean canSpawn(EntityType<LivingRock> type, ServerLevelAccessor level, MobSpawnType why, BlockPos pos, RandomSource r) {
        if (why == MobSpawnType.SPAWNER || why == MobSpawnType.SPAWN_EGG) return true;
        return pos.getY() > 0 && pos.getY() < 60 && !level.canSeeSky(pos) && Monster.checkMonsterSpawnRules(type, level, why, pos, r);
    }
}
