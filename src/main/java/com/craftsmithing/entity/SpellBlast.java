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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The blast spell: a heavy hit to everything in a wide cone in front of the caster (4 blocks), with knockback.
 * This entity is only the look of it: the blast wave from blast_wave.bbmodel, growing for a second, then gone.
 */
public class SpellBlast extends Entity {
    private static final EntityDataAccessor<String> CONCEPT = SynchedEntityData.defineId(SpellBlast.class, EntityDataSerializers.STRING);
    public static final double RANGE = 4;
    public static final int LIFE = 20;

    public SpellBlast(EntityType<? extends SpellBlast> type, Level level) { super(type, level); noPhysics = true; }

    public String concept() { return entityData.get(CONCEPT); }

    public static void blast(ServerLevel level, Player p, float damage, String concept) { blast(level, p, damage, concept, 1); }

    public static void blast(ServerLevel level, Player p, float damage, String concept, int rank) {
        com.craftsmithing.spell.Concept c = com.craftsmithing.spell.Concept.byId(concept);
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(RANGE))) {
            if (e == p || !e.isAlive() || e.isAlliedTo(p)) continue;
            Vec3 to = e.position().subtract(p.position());
            Vec3 flat = to.multiply(1, 0, 1);
            if (flat.length() > RANGE + e.getBbWidth() / 2 || Math.abs(to.y) > 2.5) continue;
            if (flat.lengthSqr() > 0.01 && flat.normalize().dot(look) < 0.5) continue; // about 120° wide in front
            if (e.hurt(level.damageSources().indirectMagic(p, p), damage)) c.onHit(e, rank, 0.8, p.position(), true);
        }
        SpellBlast fx = new SpellBlast(ModRegistry.SPELL_BLAST.get(), level);
        fx.entityData.set(CONCEPT, concept);
        fx.moveTo(p.getX() + look.x * 0.6, p.getEyeY() - 0.55, p.getZ() + look.z * 0.6, p.getYRot(), 0);
        level.addFreshEntity(fx);
        level.sendParticles(new DustParticleOptions(SpellBolt.colour(concept), 1.5f), p.getX() + look.x * 2, p.getEyeY() - 0.4, p.getZ() + look.z * 2, 25, 1.2, 0.3, 1.2, 0.05);
        level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.35f, 1.6f);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > LIFE) discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(CONCEPT, "none"); }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) { discard(); }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {}

    @Override
    public boolean shouldBeSaved() { return false; }
}
