package com.craftsmithing.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Ghosty, back from Craftsmithing v1: a little bedsheet ghost with a grin. It drifts through walls, spots a
 * player, rises up above them, giggles, then dive-bombs head first... and if it misses it face-plants into a wall, the
 * floor or a raised shield and is dizzy for 4 seconds (taking extra damage). Burns in sunlight.
 * Non-physical (craftsmithing:non_physical): physical hits do half damage, except blunt weapons and silver.
 */
public class Ghosty extends Monster {
    public static final int IDLE = 0, RISE = 1, GIGGLE = 2, DIVE = 3, STUNNED = 4, RETREAT = 5;
    public static final int GIGGLE_TICKS = 14, DIZZY_TICKS = 80;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Ghosty.class, EntityDataSerializers.INT);
    private int timer, cooldown = 20;
    private double riseY;
    private boolean solid;
    @Nullable private Vec3 wander;
    /** client only: when the current state began, for its animation */
    public int stateTick, lastState = -1;

    public Ghosty(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
        xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.FLYING_SPEED, 0.4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STATE, IDLE);
    }

    public int state() { return entityData.get(STATE); }
    private void setState(int s) { entityData.set(STATE, s); timer = 0; }

    @Override protected void registerGoals() {}
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}
    @Override public boolean isPushable() { return state() == STUNNED; }

    @Nullable
    private Player findTarget() {
        Player p = level().getNearestPlayer(this, 16);
        if (p == null || p.isCreative() || p.isSpectator() || !hasLineOfSight(p)) return null;
        return p;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (state() != lastState) { lastState = state(); stateTick = tickCount; }
            if (state() == STUNNED && tickCount % 3 == 0) {
                double a = tickCount * 0.5;
                level().addParticle(ParticleTypes.ENCHANTED_HIT, getX() + Math.cos(a) * 0.45, getY() + 1.35, getZ() + Math.sin(a) * 0.45, 0, 0, 0);
            }
            return;
        }
        if (isSunBurnTick()) igniteForSeconds(8);
        timer++;
        if (cooldown > 0) cooldown--;
        int s = state();
        setNoGravity(s != STUNNED);
        // drifts through walls, except while diving (once clear of blocks) and while dizzy on the ground
        if (s == DIVE && !solid && level().noCollision(this)) solid = true;
        noPhysics = !((s == DIVE && solid) || s == STUNNED);
        Player target = s == DIVE || s == RISE || s == GIGGLE ? (getTarget() instanceof Player p ? p : null) : findTarget();
        Vec3 v = getDeltaMovement();
        switch (s) {
            case IDLE -> {
                if (target != null && cooldown == 0) {
                    setTarget(target);
                    riseY = target.getY() + 6 + random.nextInt(3);
                    setState(RISE);
                    break;
                }
                if (wander == null || timer % 70 == 0 || position().distanceToSqr(wander) < 1) {
                    BlockPos ground = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                            BlockPos.containing(getX() + random.nextInt(13) - 6, 0, getZ() + random.nextInt(13) - 6));
                    wander = new Vec3(ground.getX() + 0.5, ground.getY() + 2 + random.nextInt(4), ground.getZ() + 0.5);
                }
                Vec3 to = wander.subtract(position());
                v = to.lengthSqr() > 0.01 ? to.normalize().scale(0.07) : Vec3.ZERO;
                v = v.add(0, Math.sin(tickCount * 0.1) * 0.01, 0);
                face(v);
            }
            case RISE -> {
                if (target == null) { setState(IDLE); break; }
                Vec3 off = position().subtract(target.position()).multiply(1, 0, 1);
                double dist = off.length();
                Vec3 side = dist > 0.1 ? off.normalize() : new Vec3(1, 0, 0);
                Vec3 goal = target.position().add(side.scale(4)).add(0, riseY - target.getY(), 0);
                Vec3 to = goal.subtract(position());
                v = to.lengthSqr() > 0.04 ? to.normalize().scale(0.32) : Vec3.ZERO;
                lookAt(target);
                if (getY() >= riseY - 0.6 || timer > 50) {
                    setState(GIGGLE);
                    playSound(SoundEvents.WITCH_CELEBRATE, 1.2f, 1.7f + random.nextFloat() * 0.2f);
                }
            }
            case GIGGLE -> {
                v = v.scale(0.5).add(0, Math.sin(timer * 0.8) * 0.02, 0);
                if (target == null) { setState(IDLE); break; }
                lookAt(target);
                if (timer > GIGGLE_TICKS) {
                    v = target.getEyePosition().subtract(position().add(0, 0.6, 0)).normalize().scale(1.0);
                    solid = false;
                    setState(DIVE);
                    playSound(SoundEvents.PHANTOM_SWOOP, 1f, 1.6f);
                }
            }
            case DIVE -> {
                if (target != null && target.isAlive()) {
                    Vec3 want = target.getEyePosition().subtract(position().add(0, 0.6, 0)).normalize().scale(1.0);
                    v = v.scale(0.96).add(want.scale(0.04)).normalize().scale(1.0);
                    if (getBoundingBox().inflate(0.25).intersects(target.getBoundingBox())) {
                        Vec3 look = target.getLookAngle();
                        Vec3 toMe = position().subtract(target.position()).normalize();
                        if (target.isBlocking() && look.dot(toMe) > 0.2) {
                            playSound(SoundEvents.SHIELD_BLOCK, 1f, 1f);
                            stun();
                        } else {
                            target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                            setState(RETREAT);
                            v = v.scale(-0.4).add(0, 0.5, 0);
                        }
                        break;
                    }
                }
                face(v);
                if (solid && (horizontalCollision || verticalCollision || onGround())) { stun(); v = Vec3.ZERO; break; }
                if (timer > 50) setState(RETREAT);
            }
            case STUNNED -> {
                v = new Vec3(v.x * 0.6, v.y, v.z * 0.6);
                if (timer > DIZZY_TICKS) { setState(IDLE); cooldown = 30; }
            }
            case RETREAT -> {
                v = v.scale(0.8).add(0, 0.05, 0);
                if (timer > 20) { setState(IDLE); cooldown = 40; setTarget(null); }
            }
            default -> setState(IDLE);
        }
        setDeltaMovement(v);
    }

    private void stun() {
        setState(STUNNED);
        playSound(SoundEvents.WOOL_HIT, 1.5f, 0.6f);
        playSound(SoundEvents.WITCH_CELEBRATE, 0.6f, 0.9f);
    }

    private void face(Vec3 v) {
        if (v.horizontalDistanceSqr() < 1e-4) return;
        float yaw = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90f;
        setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
    }

    private void lookAt(Player p) { face(p.position().subtract(position())); }

    @Override
    public void travel(Vec3 input) {
        if (state() == STUNNED) { super.travel(input); return; }
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL)) return false; // it's a ghost
        if (state() == STUNNED) amount *= 1.5f; // dizzy: easy to hit hard
        boolean r = super.hurt(source, amount);
        if (r && state() == IDLE && source.getEntity() instanceof Player p && !p.isCreative()) setTarget(p);
        return r;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.VEX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.VEX_DEATH; }
    @Override public float getVoicePitch() { return 0.75f + random.nextFloat() * 0.1f; }

    /** at night, under the open sky */
    public static boolean canSpawn(EntityType<Ghosty> type, ServerLevelAccessor level, MobSpawnType why, BlockPos pos, RandomSource r) {
        if (why == MobSpawnType.SPAWNER || why == MobSpawnType.SPAWN_EGG) return true;
        return level.getLevel().isNight() && level.canSeeSky(pos) && Monster.checkMonsterSpawnRules(type, level, why, pos, r);
    }
}
