package com.craftsmithing.combat;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.forge.MetalEffects;
import com.craftsmithing.part.PartMaterial;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Blast damage (data/craftsmithing/damage_type/blast.json, counted as an explosion, so Blast Protection helps).
 * Lesser explosives only hurt: no blocks break. Concrete creatures crack (x1.5); non-physical ones barely notice (x0.5).
 */
public final class Blast {
    public static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, Craftsmithing.id("blast"));
    public static final float WEAK = 1.5f, RESIST = 0.5f;
    /** weapons that deal blast damage (for tooltips and the bestiary) */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WEAPONS =
            net.minecraft.tags.TagKey.create(Registries.ITEM, Craftsmithing.id("blast_weapons"));

    public static float multiplier(@Nullable MobKind kind) {
        return kind == MobKind.CONCRETE ? WEAK : kind == MobKind.NON_PHYSICAL ? RESIST : 1;
    }

    /**
     * A lesser explosion at a point: damage falls to half at the edge of the radius, walls shield you, and a gold or
     * silver casing adds its usual bonus against constructs or the paranormal.
     */
    public static void lesser(ServerLevel level, Vec3 at, Entity source, @Nullable Entity owner, float damage, float radius, @Nullable PartMaterial casing) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f, 1.1f + level.random.nextFloat() * 0.2f);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.4, 0.3, 0.4, 0);
        level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 20, radius * 0.3, 0.3, radius * 0.3, 0.05);
        DamageSource src = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TYPE), source, owner);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius))) {
            Vec3 c = e.getBoundingBox().getCenter();
            double d = c.distanceTo(at);
            if (d > radius || !e.isAlive()) continue;
            if (level.clip(new ClipContext(at, c, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source)).getType() == HitResult.Type.BLOCK
                    && level.clip(new ClipContext(at, e.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source)).getType() == HitResult.Type.BLOCK)
                continue; // behind a wall
            float amount = damage * (float) (1 - 0.5 * d / radius);
            if (casing == PartMaterial.GOLD && MetalEffects.construct(e)) amount *= MetalEffects.BONUS;
            if (casing == PartMaterial.SILVER && MetalEffects.paranormal(e)) amount *= MetalEffects.BONUS;
            e.hurt(src, amount);
            Vec3 push = c.subtract(at).normalize().scale(0.6 * (1 - d / radius));
            e.push(push.x, push.y * 0.5 + 0.2, push.z);
        }
    }

    private Blast() {}
}
