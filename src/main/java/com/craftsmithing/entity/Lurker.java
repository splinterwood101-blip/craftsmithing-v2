package com.craftsmithing.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * The Lurker: the creeper's angry cousin. It doesn't explode; it spots a target (a little hop), then lowers its horns
 * and charges in a straight line, knocking whatever it hits far back (off cliffs, ideally). Hitting it mid-charge stops
 * the charge. Hunts players and other monsters, but leaves creepers, animals, villagers and iron golems alone, and
 * iron golems leave it alone (it isn't an Enemy). Scared of cats. Thick hide: natural armor 6. Organic.
 */
public class Lurker extends PathfinderMob {
    public static final int IDLE = 0, SPOT = 1, CHARGE = 2;
    public static final int SPOT_TICKS = 10, CHARGE_TICKS = 40, REST_TICKS = 30;
    static final double CHARGE_SPEED = 0.55;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Lurker.class, EntityDataSerializers.INT);
    private int timer, rest;
    private Vec3 heading = Vec3.ZERO;
    /** client only: when the current state began, for its animation */
    public int stateTick, lastState = -1;

    public Lurker(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); xpReward = 5; }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ARMOR, 6).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(STATE, IDLE); }

    public int state() { return entityData.get(STATE); }
    private void setState(int s) { entityData.set(STATE, s); timer = 0; }

    /** players, and monsters that aren't creepers or other lurkers */
    static boolean prey(LivingEntity e) {
        return e instanceof Player || (e instanceof Enemy && !(e instanceof Creeper) && !(e instanceof Lurker));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Ocelot.class, 6, 1, 1.2));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Cat.class, 6, 1, 1.2));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, e -> prey(e) && !(e instanceof Player)));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (state() != lastState) { lastState = state(); stateTick = tickCount; }
            return;
        }
        timer++;
        if (rest > 0) rest--;
        LivingEntity t = getTarget();
        if (t != null && (!t.isAlive() || (t instanceof Player p && (p.isCreative() || p.isSpectator())))) { setTarget(null); t = null; }
        switch (state()) {
            case IDLE -> {
                if (t == null) break;
                if (rest == 0 && distanceToSqr(t) < 14 * 14 && hasLineOfSight(t)) {
                    getNavigation().stop();
                    setState(SPOT);
                    playSound(SoundEvents.GOAT_PREPARE_RAM, 1, 0.8f);
                } else if (distanceToSqr(t) > 6 * 6 || rest > 0) getNavigation().moveTo(t, 1.0);
            }
            case SPOT -> { // the hop: stands still, eyes on the target
                getNavigation().stop();
                if (t != null) { getLookControl().setLookAt(t, 30, 30); face(t.position().subtract(position())); }
                if (timer >= SPOT_TICKS) {
                    if (t == null) { setState(IDLE); break; }
                    Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
                    heading = d.lengthSqr() < 1e-4 ? getLookAngle().multiply(1, 0, 1).normalize() : d.normalize();
                    setState(CHARGE);
                    playSound(SoundEvents.RAVAGER_ROAR, 0.6f, 1.6f);
                }
            }
            case CHARGE -> {
                face(heading);
                setDeltaMovement(heading.x * CHARGE_SPEED, getDeltaMovement().y, heading.z * CHARGE_SPEED);
                for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3), e -> e != this && !(e instanceof Player p && (p.isCreative() || p.isSpectator())) && (prey(e) || e == getTarget()))) {
                    hit.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                    hit.knockback(2.2, -heading.x, -heading.z);
                    hit.push(0, 0.45, 0);
                    hit.hurtMarked = true;
                    playSound(SoundEvents.GOAT_RAM_IMPACT, 1.2f, 0.9f);
                    endCharge();
                    return;
                }
                if (horizontalCollision) { playSound(SoundEvents.GOAT_HORN_BREAK, 0.6f, 1.2f); endCharge(); }
                else if (timer >= CHARGE_TICKS) endCharge();
            }
            default -> setState(IDLE);
        }
    }

    private void endCharge() { setState(IDLE); rest = REST_TICKS; setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2)); }

    private void face(Vec3 v) {
        if (v.horizontalDistanceSqr() < 1e-4) return;
        float yaw = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90f;
        setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
    }

    /** a hit interrupts the spotting hop or the charge */
    @Override
    public boolean hurt(DamageSource src, float amount) {
        boolean r = super.hurt(src, amount);
        if (r && !level().isClientSide && state() != IDLE && src.getEntity() != null) { setState(IDLE); rest = REST_TICKS / 2; }
        return r;
    }

    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.CREEPER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.CREEPER_DEATH; }

    /** like creepers: the Overworld, in the dark */
    public static boolean canSpawn(EntityType<Lurker> type, ServerLevelAccessor level, MobSpawnType why, BlockPos pos, RandomSource r) {
        if (why == MobSpawnType.SPAWNER || why == MobSpawnType.SPAWN_EGG) return true;
        return level.getDifficulty() != Difficulty.PEACEFUL && Monster.isDarkEnoughToSpawn(level, pos, r) && checkMobSpawnRules(type, level, why, pos, r);
    }
}
