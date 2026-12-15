package com.craftsmithing.entity;

import com.craftsmithing.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A splash of water or lava from a spewer. Flies about 8 blocks.
 * Water: pushes things back, puts out burning mobs and fire, and hurts fire mobs and endermen (1 heart).
 * Lava: half a heart and sets things alight; never places lava, so it can't grief.
 * After a hit the target is safe for only as long as the spewer's fan takes to fire again (faster fan, shorter safety).
 */
public class SpewerShot extends ThrowableProjectile {
    private static final EntityDataAccessor<Boolean> LAVA = SynchedEntityData.defineId(SpewerShot.class, EntityDataSerializers.BOOLEAN);
    public static final int LIFE = 8;
    public static final float WATER_DAMAGE = 2, LAVA_DAMAGE = 1;
    /** ticks between the spewer's shots: how long a hit target stays safe */
    private int interval = 10;

    public SpewerShot(EntityType<? extends SpewerShot> type, Level level) { super(type, level); }

    public SpewerShot(Level level, LivingEntity owner, boolean lava, int interval) {
        super(ModRegistry.SPEWER_SHOT.get(), owner, level);
        entityData.set(LAVA, lava);
        this.interval = interval;
    }

    public boolean lava() { return entityData.get(LAVA); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(LAVA, false); }
    @Override protected double getDefaultGravity() { return 0.015; }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide) {
            if (random.nextInt(2) == 0) level().addParticle(lava() ? ParticleTypes.FALLING_LAVA : ParticleTypes.FALLING_WATER, getX(), getY(), getZ(), 0, 0, 0);
            if (lava() && random.nextInt(3) == 0) level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0.02, 0);
            return;
        }
        // water goes straight through fire (it has no hitbox), so put it out on the way
        if (!lava()) douse(blockPosition());
        if (lava() && isInWater()) { fizz(); discard(); return; }
        if (tickCount > LIFE) discard();
    }

    private DamageSource source(ResourceKey<DamageType> type) {
        return new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), this, getOwner());
    }

    @Override
    protected void onHitEntity(EntityHitResult r) {
        super.onHitEntity(r);
        if (level().isClientSide) return;
        Entity e = r.getEntity();
        Vec3 v = getDeltaMovement();
        if (lava()) {
            if (e instanceof LivingEntity t && !t.fireImmune()) {
                t.igniteForSeconds(4);
                hit(t, source(DamageTypes.IN_FIRE), LAVA_DAMAGE);
            }
        } else {
            if (e.isOnFire()) { e.setRemainingFireTicks(0); playSound(SoundEvents.FIRE_EXTINGUISH, 0.4f, 1.6f); }
            if (e instanceof LivingEntity t) {
                if (t.isSensitiveToWater() || t.fireImmune()) hit(t, source(DamageTypes.DROWN), WATER_DAMAGE);
                t.knockback(0.35, -v.x, -v.z);
                t.hurtMarked = true;
            } else e.push(v.x * 0.2, 0.02, v.z * 0.2);
        }
        splash();
        discard();
    }

    /** damage, then only a short safe time: the fan's firing gap (vanilla gives 10 ticks) */
    private void hit(LivingEntity t, DamageSource src, float dmg) {
        if (t.hurt(src, dmg)) t.invulnerableTime = 10 + Math.max(1, interval);
    }

    @Override
    protected void onHitBlock(BlockHitResult r) {
        super.onHitBlock(r);
        if (level().isClientSide) return;
        if (!lava()) {
            douse(r.getBlockPos());
            douse(r.getBlockPos().relative(r.getDirection()));
        }
        splash();
        discard();
    }

    private void douse(BlockPos p) {
        BlockState st = level().getBlockState(p);
        if (st.is(BlockTags.FIRE)) {
            level().removeBlock(p, false);
            fizz();
        } else if (st.getBlock() instanceof CampfireBlock && st.getValue(CampfireBlock.LIT)) {
            CampfireBlock.dowse(getOwner(), level(), p, st);
            level().setBlock(p, st.setValue(CampfireBlock.LIT, false), 11);
            fizz();
        }
    }

    private void fizz() {
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.5f, 1.4f + random.nextFloat() * 0.4f);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 4, 0.1, 0.1, 0.1, 0.02);
    }

    private void splash() {
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(lava() ? ParticleTypes.LAVA : ParticleTypes.SPLASH, getX(), getY(), getZ(), lava() ? 2 : 6, 0.15, 0.1, 0.15, 0.1);
    }
}
