package com.craftsmithing.entity;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.combat.Blast;
import com.craftsmithing.item.PrimitiveGrenadeItem;
import com.craftsmithing.part.SwordParts;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** A thrown primitive grenade: bounces about for its 3 second fuse, then goes off (see Blast.lesser). */
public class PrimitiveGrenade extends ThrowableItemProjectile {
    private int fuse = PrimitiveGrenadeItem.FUSE;

    public PrimitiveGrenade(EntityType<? extends PrimitiveGrenade> type, Level level) { super(type, level); }

    public PrimitiveGrenade(Level level, LivingEntity owner) { super(ModRegistry.PRIMITIVE_GRENADE_ENTITY.get(), owner, level); }

    @Override protected Item getDefaultItem() { return ModRegistry.PRIMITIVE_GRENADE.get(); }
    @Override protected double getDefaultGravity() { return 0.05; }

    public SwordParts parts() { return PrimitiveGrenadeItem.parts(getItem()); }

    /** true once it has come to rest (the renderer stops it tumbling) */
    public boolean resting() { return onGround() || getDeltaMovement().lengthSqr() < 0.004; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 2 == 0) level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.3, getZ(), 0, 0.02, 0);
            return;
        }
        if (--fuse <= 0) {
            SwordParts p = parts();
            Blast.lesser((ServerLevel) level(), position().add(0, 0.25, 0), this, getOwner(), PrimitiveGrenadeItem.damage(p), PrimitiveGrenadeItem.radius(p), p.bladeMat());
            // horn parts survive the blast and can be used again; only the powder is gone
            if (p.bladeMat() == com.craftsmithing.part.PartMaterial.HORN) spawnAtLocation(com.craftsmithing.part.PartType.GRENADE_BASE.make("horn").copyWithCount(1));
            if (p.hiltMat() == com.craftsmithing.part.PartMaterial.HORN) spawnAtLocation(com.craftsmithing.part.PartType.GRENADE_TRIGGER.make("horn").copyWithCount(1));
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult r) {
        super.onHitBlock(r);
        Vec3 v = getDeltaMovement();
        if (v.length() > 0.2) playSound(SoundEvents.STONE_HIT, 0.5f, 1.6f);
        v = switch (r.getDirection().getAxis()) {
            case X -> new Vec3(-v.x * 0.45, v.y * 0.7, v.z * 0.7);
            case Z -> new Vec3(v.x * 0.7, v.y * 0.7, -v.z * 0.45);
            case Y -> new Vec3(v.x * 0.6, Math.abs(v.y) < 0.15 ? 0 : -v.y * 0.4, v.z * 0.6);
        };
        setDeltaMovement(v);
    }

    @Override
    protected void onHitEntity(EntityHitResult r) { setDeltaMovement(getDeltaMovement().scale(-0.25)); } // bonks off, no damage

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("Fuse", fuse); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); fuse = t.getInt("Fuse"); }
}
