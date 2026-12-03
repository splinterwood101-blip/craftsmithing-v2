package com.craftsmithing.entity;

import com.craftsmithing.ModRegistry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

/** The bolt spell: a small, weak projectile that flies straight (no gravity) for 2 seconds. */
public class SpellBolt extends ThrowableProjectile {
    private static final EntityDataAccessor<String> CONCEPT = SynchedEntityData.defineId(SpellBolt.class, EntityDataSerializers.STRING);
    /** the mind colour (no concept) */
    public static final Vector3f PURPLE = new Vector3f(0.69f, 0.36f, 0.94f);
    private float damage = 3;

    public SpellBolt(EntityType<? extends SpellBolt> type, Level level) { super(type, level); }

    private int rank = 1;

    public SpellBolt(Level level, LivingEntity owner, float damage, String concept, int rank) {
        this(level, owner, damage, concept);
        this.rank = rank;
    }

    public SpellBolt(Level level, LivingEntity owner, float damage, String concept) {
        super(ModRegistry.SPELL_BOLT.get(), owner, level);
        this.damage = damage;
        entityData.set(CONCEPT, concept);
    }

    public String concept() { return entityData.get(CONCEPT); }

    /** the concept's colour for particles */
    public static Vector3f colour(String concept) {
        return switch (concept) {
            case "earth" -> new Vector3f(0.49f, 0.35f, 0.21f);
            case "rot" -> new Vector3f(0.40f, 0.52f, 0.17f);
            default -> PURPLE;
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(CONCEPT, "none"); }

    @Override
    protected double getDefaultGravity() { return 0; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) level().addParticle(new DustParticleOptions(colour(concept()), 0.8f), getX(), getY() + 0.1, getZ(), 0, 0, 0);
        else if (tickCount > 40) discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (hit.getEntity().hurt(damageSources().indirectMagic(this, getOwner()), damage) && hit.getEntity() instanceof LivingEntity le)
            com.craftsmithing.spell.Concept.byId(concept()).onHit(le, rank, 0.4, position().subtract(getDeltaMovement()), false);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(new DustParticleOptions(colour(concept()), 1.2f), getX(), getY(), getZ(), 12, 0.2, 0.2, 0.2, 0.05);
            sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1f, 1.2f);
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putFloat("Damage", damage); t.putString("Concept", concept()); t.putInt("Rank", rank); }

    @Override
    public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); damage = t.getFloat("Damage"); entityData.set(CONCEPT, t.getString("Concept")); rank = t.contains("Rank") ? t.getInt("Rank") : 1; }
}
