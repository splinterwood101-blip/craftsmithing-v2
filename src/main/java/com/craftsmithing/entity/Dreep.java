package com.craftsmithing.entity;

import com.craftsmithing.ModRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

import java.util.EnumSet;
import java.util.List;

/**
 * The Dreep: not a sheep, but it lives in sheep flocks and guards them. A carnivore: it bites wolves and foxes on
 * sight, and anything that hurts a sheep near it; wolves that take it for prey get double bites back. Neutral to
 * players unless hurt, and shearing hurts it (its wool is its body), so it bites the shearer. Feed it meat and it
 * shakes off its spare wool calmly; the wool takes 5 minutes to grow back. Breeds with meat once its wool is back.
 * Comes in the 16 dye colours and can be dyed. Organic, Farm Animals faction.
 */
public class Dreep extends Animal {
    private static final EntityDataAccessor<Integer> COLOUR = SynchedEntityData.defineId(Dreep.class, EntityDataSerializers.INT);
    public static final int REGROW = 6000, SHAKE_TICKS = 30, BITE_TICKS = 16;
    /** ticks until its spare wool has grown back (0 = ready) */
    private int regrow;
    /** client only: animation timers */
    public int shakeAnim, biteAnim;

    public Dreep(EntityType<? extends Animal> type, Level level) { super(type, level); xpReward = 3; }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(COLOUR, 0); }
    public DyeColor colour() { return DyeColor.byId(entityData.get(COLOUR)); }
    public void setColour(DyeColor c) { entityData.set(COLOUR, c.getId()); }
    public boolean woolReady() { return regrow <= 0; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, s -> s.is(ItemTags.MEAT), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new GuardFlockGoal());
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Wolf.class, 10, true, false, w -> !((Wolf) w).isTame() && !isBaby()));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Fox.class, 10, true, false, f -> !isBaby()));
    }

    /** bites whoever has just hurt a sheep near it */
    class GuardFlockGoal extends Goal {
        private LivingEntity bully;
        private int recheck;
        GuardFlockGoal() { setFlags(EnumSet.of(Flag.TARGET)); }

        @Override
        public boolean canUse() {
            if (isBaby() || --recheck > 0) return false;
            recheck = 10;
            List<Sheep> flock = level().getEntitiesOfClass(Sheep.class, getBoundingBox().inflate(12, 4, 12));
            for (Sheep s : flock) {
                LivingEntity by = s.getLastHurtByMob();
                if (by != null && by.isAlive() && !(by instanceof Dreep) && s.tickCount - s.getLastHurtByMobTimestamp() < 100
                        && !(by instanceof Player p && (p.isCreative() || p.isSpectator()))) { bully = by; return true; }
            }
            return false;
        }

        @Override public void start() { setTarget(bully); super.start(); }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, (byte) 4);
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof Wolf w) { w.invulnerableTime = 0; w.hurt(damageSources().mobAttack(this), 4); } // the tables have turned
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) biteAnim = BITE_TICKS;
        else if (id == 61) shakeAnim = SHAKE_TICKS;
        else super.handleEntityEvent(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) { if (shakeAnim > 0) shakeAnim--; if (biteAnim > 0) biteAnim--; }
        else if (regrow > 0) regrow--;
    }

    private void dropWool(int n) {
        for (int i = 0; i < n; i++) {
            var it = spawnAtLocation(new ItemStack(ModRegistry.DREEP_WOOL.get(colour()).get()), 0.8f);
            if (it != null) it.setDeltaMovement(it.getDeltaMovement().add((random.nextFloat() - random.nextFloat()) * 0.1f,
                    random.nextFloat() * 0.05f, (random.nextFloat() - random.nextFloat()) * 0.1f));
        }
    }

    /** killed: 1-2 wool in its colour, nothing else */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource src, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, src, recentlyHit);
        if (!isBaby()) dropWool(1 + random.nextInt(2));
    }

    @Override public boolean isFood(ItemStack s) { return s.is(ItemTags.MEAT); }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        // shears: its wool is its body, so this hurts, and it bites back
        if (held.is(Items.SHEARS) && !isBaby()) {
            if (!level().isClientSide) {
                level().playSound(null, this, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1, 1);
                if (woolReady()) { dropWool(1 + random.nextInt(3)); regrow = REGROW; }
                hurt(damageSources().playerAttack(p), 2);
                held.hurtAndBreak(1, p, getSlotForHand(hand));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        // dye, like a sheep
        if (held.getItem() instanceof DyeItem dye && dye.getDyeColor() != colour() && !isBaby()) {
            if (!level().isClientSide) {
                setColour(dye.getDyeColor());
                level().playSound(null, this, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1, 1);
                held.consume(1, p);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        // meat: shakes off its spare wool (no anger) and is ready to breed; with no wool ready it just eats
        if (isFood(held) && !isBaby()) {
            if (!level().isClientSide) {
                usePlayerItem(p, hand, held);
                playSound(SoundEvents.GENERIC_EAT, 1, 0.8f);
                if (getTarget() == p) setTarget(null);
                if (woolReady()) {
                    level().broadcastEntityEvent(this, (byte) 61);
                    dropWool(1 + random.nextInt(3));
                    regrow = REGROW;
                    if (getAge() == 0 && canFallInLove()) setInLove(p);
                } else heal(2);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(p, hand);
    }

    @Override
    public Dreep getBreedOffspring(ServerLevel level, AgeableMob other) {
        Dreep baby = ModRegistry.DREEP.get().create(level);
        if (baby != null) baby.setColour(random.nextBoolean() || !(other instanceof Dreep d) ? colour() : d.colour());
        return baby;
    }

    /** mostly white, like sheep, with a few of every other colour */
    public static DyeColor randomColour(RandomSource r) {
        int n = r.nextInt(100);
        if (n < 70) return DyeColor.WHITE;
        if (n < 75) return DyeColor.GRAY;
        if (n < 80) return DyeColor.LIGHT_GRAY;
        if (n < 85) return DyeColor.BLACK;
        if (n < 89) return DyeColor.BROWN;
        DyeColor[] rest = {DyeColor.ORANGE, DyeColor.MAGENTA, DyeColor.LIGHT_BLUE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.PINK,
                DyeColor.CYAN, DyeColor.PURPLE, DyeColor.BLUE, DyeColor.GREEN, DyeColor.RED};
        return rest[r.nextInt(rest.length)];
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType why, SpawnGroupData data) {
        setColour(randomColour(level.getRandom()));
        return super.finalizeSpawn(level, diff, why, data);
    }

    /** a dreep joins about one wild flock in three */
    public static void sheepSpawned(FinalizeSpawnEvent e) {
        if (!(e.getEntity() instanceof Sheep sheep) || sheep.isBaby()) return;
        MobSpawnType why = e.getSpawnType();
        if (why != MobSpawnType.NATURAL && why != MobSpawnType.CHUNK_GENERATION) return;
        if (e.getLevel().getRandom().nextInt(10) != 0) return;
        Dreep d = ModRegistry.DREEP.get().create(e.getLevel().getLevel());
        if (d == null) return;
        d.moveTo(e.getX(), e.getY(), e.getZ(), e.getLevel().getRandom().nextFloat() * 360, 0);
        d.finalizeSpawn(e.getLevel(), e.getDifficulty(), why, null);
        e.getLevel().addFreshEntity(d);
    }

    /** wild wolves sometimes take a dreep for prey */
    public static void wolfJoined(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof Wolf w)) return;
        w.targetSelector.addGoal(5, new NonTameRandomTargetGoal<>(w, Dreep.class, false, null));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Colour", colour().getId());
        tag.putInt("Regrow", regrow);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setColour(DyeColor.byId(tag.getInt("Colour")));
        regrow = tag.getInt("Regrow");
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SHEEP_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOLF_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SHEEP_DEATH; }
    @Override public float getVoicePitch() { return 0.6f + random.nextFloat() * 0.1f; } // a deeper bleat than a sheep's
}
